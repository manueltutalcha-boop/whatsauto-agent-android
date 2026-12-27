package com.whatsauto.agent.domain

import com.whatsauto.agent.data.local.MatchType
import com.whatsauto.agent.data.local.ReplyRuleEntity
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class MatchResult(
    val rule: ReplyRuleEntity,
    val renderedReply: String,
    val matchedKeyword: String?,
    val normalizedIncoming: String,
    val matchedDetail: String? = null
)

data class KeywordSentenceMatch(
    val keyword: String,
    val matchedTokens: List<String>,
    val isExact: Boolean,
    val detail: String
)

enum class CallNotificationKind {
    MISSED_CALL,
    ACTIVE_OR_INCOMING_CALL,
    NOT_A_CALL
}

class RuleMatcherEngine {

    private val multiWhitespaceRegex = Regex("\\s+")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault())

    private val spanishConnectors = setOf(
        "a", "al", "de", "el", "en", "es", "la", "lo", "mi", "o", "su", "tu", "un", "y", "e", "u"
    )

    private val activeOrIncomingCallPhrases = listOf(
        "llamada entrante",
        "videollamada entrante",
        "llamada de voz entrante",
        "llamada en curso",
        "videollamada en curso",
        "en curso",
        "llamando",
        "incoming voice call",
        "incoming video call",
        "incoming call",
        "ongoing call",
        "ongoing voice call",
        "ongoing video call",
        "calling",
        "ringing"
    )

    private val missedCallPhrases = listOf(
        "llamada de voz perdida",
        "videollamada perdida",
        "llamada perdida",
        "missed voice call",
        "missed video call",
        "missed call"
    )

    fun normalize(input: String): String = TextNormalizer.normalize(input)

    fun extractFirstName(senderName: String): String {
        val trimmed = senderName.trim()
        if (trimmed.isEmpty()) return "amigo"
        val firstToken = trimmed.split(multiWhitespaceRegex).firstOrNull { it.isNotBlank() }.orEmpty()
        return firstToken.ifEmpty { "amigo" }
    }

    fun renderTemplate(
        template: String,
        senderName: String,
        now: LocalDateTime = LocalDateTime.now()
    ): String {
        val firstName = extractFirstName(senderName)
        val formattedTime = timeFormatter.format(now)
        val formattedDate = dateFormatter.format(now)
        return template
            .replace("{nombre}", firstName, ignoreCase = true)
            .replace("{hora}", formattedTime, ignoreCase = true)
            .replace("{fecha}", formattedDate, ignoreCase = true)
    }

    fun isWithinSchedule(
        now: LocalTime,
        startMinutes: Int,
        endMinutes: Int,
        scheduleEnabled: Boolean
    ): Boolean {
        if (!scheduleEnabled) return true
        val start = startMinutes.coerceIn(0, 1439)
        val end = endMinutes.coerceIn(0, 1439)
        if (start == end) return true
        val current = now.hour * 60 + now.minute
        return if (start < end) {
            current in start..end
        } else {
            current >= start || current <= end
        }
    }

    fun isContactBlocked(
        senderName: String,
        contactsCsv: String,
        useWhitelistMode: Boolean
    ): Boolean {
        val entries = contactsCsv
            .split(",", "\n", ";")
            .map { normalize(it) }
            .filter { it.isNotEmpty() }

        if (entries.isEmpty()) {
            return false
        }

        val normalizedSender = normalize(senderName)
        if (normalizedSender.isEmpty()) {
            return useWhitelistMode
        }

        val listed = entries.any { entry ->
            normalizedSender == entry || normalizedSender.contains(entry)
        }
        return if (useWhitelistMode) !listed else listed
    }

    fun classifyCallNotification(
        category: String?,
        title: String,
        text: String
    ): CallNotificationKind {
        val combined = normalize("$title $text")
        val normalizedCategory = category?.lowercase(Locale.ROOT).orEmpty()

        val hasMissedPhrase = missedCallPhrases.any { phrase -> combined.contains(phrase) }
        val hasActiveOrIncomingPhrase = activeOrIncomingCallPhrases.any { phrase ->
            combined.contains(phrase)
        }

        if (hasActiveOrIncomingPhrase && !hasMissedPhrase) {
            return CallNotificationKind.ACTIVE_OR_INCOMING_CALL
        }
        if (normalizedCategory == "call" && !hasMissedPhrase) {
            return CallNotificationKind.ACTIVE_OR_INCOMING_CALL
        }
        if (normalizedCategory == "missed_call" || hasMissedPhrase) {
            return CallNotificationKind.MISSED_CALL
        }
        return CallNotificationKind.NOT_A_CALL
    }

    fun extractMissedCallSender(
        title: String,
        text: String,
        conversationTitle: String = ""
    ): String {
        val trimmedTitle = title.trim()
        val normalizedTitle = normalize(trimmedTitle)
        val titleIsCallLabel = missedCallPhrases.any { normalizedTitle.contains(it) }

        if (trimmedTitle.isNotEmpty() && !titleIsCallLabel) {
            return trimmedTitle
        }

        val fromRegex = Regex(
            "(?:llamada(?:\\s+de\\s+voz)?\\s+perdida\\s+de|videollamada\\s+perdida\\s+de|missed\\s+(?:voice\\s+|video\\s+)?call\\s+from)\\s+(.+)",
            RegexOption.IGNORE_CASE
        )
        listOf(trimmedTitle, text.trim(), conversationTitle.trim()).forEach { candidate ->
            val match = fromRegex.find(candidate)
            if (match != null) {
                val extracted = match.groupValues[1].trim()
                if (extracted.isNotEmpty()) return extracted
            }
        }

        val trimmedText = text.trim()
        val normalizedText = normalize(trimmedText)
        val textIsCallLabel = missedCallPhrases.any { normalizedText.contains(it) }
        if (trimmedText.isNotEmpty() && !textIsCallLabel) {
            return trimmedText
        }

        return conversationTitle.trim().ifEmpty { trimmedTitle }
    }

    fun findMissedCallMatch(
        senderName: String,
        rules: List<ReplyRuleEntity>,
        now: LocalDateTime = LocalDateTime.now()
    ): MatchResult? {
        val missedCallRule = rules
            .filter { it.isEnabled && it.matchType == MatchType.MISSED_CALL }
            .sortedWith(compareBy<ReplyRuleEntity> { it.priority }.thenBy { it.id })
            .firstOrNull() ?: return null

        val rendered = renderTemplate(missedCallRule.replyTemplate, senderName, now)
        return MatchResult(
            rule = missedCallRule,
            renderedReply = rendered,
            matchedKeyword = "llamada perdida",
            normalizedIncoming = "llamada perdida",
            matchedDetail = "Llamada perdida de WhatsApp"
        )
    }

    fun findMatch(
        incomingMessage: String,
        senderName: String,
        rules: List<ReplyRuleEntity>,
        now: LocalDateTime = LocalDateTime.now()
    ): MatchResult? {
        val normalizedIncoming = normalize(incomingMessage)
        if (normalizedIncoming.isEmpty()) return null

        val sentenceTokens = TextNormalizer.tokenize(normalizedIncoming)
        if (sentenceTokens.isEmpty()) return null
        val tokenPhonetics = sentenceTokens.map { TextNormalizer.toSpanishPhonetic(it) }

        val orderedActiveRules = rules
            .filter { it.isEnabled && it.matchType != MatchType.MISSED_CALL }
            .sortedWith(
                compareBy<ReplyRuleEntity> { it.priority }
                    .thenBy { if (it.matchType == MatchType.FALLBACK) 1 else 0 }
                    .thenBy { it.id }
            )

        for (rule in orderedActiveRules) {
            val match = evaluateRule(
                normalizedMessage = normalizedIncoming,
                sentenceTokens = sentenceTokens,
                tokenPhonetics = tokenPhonetics,
                rule = rule
            )
            if (match != null) {
                val rendered = renderTemplate(rule.replyTemplate, senderName, now)
                return MatchResult(
                    rule = rule,
                    renderedReply = rendered,
                    matchedKeyword = match.keyword.ifEmpty { null },
                    normalizedIncoming = normalizedIncoming,
                    matchedDetail = match.detail
                )
            }
        }
        return null
    }

    /**
     * Evaluates whether [rawKeyword] (single word or multi-word phrase) matches anywhere inside
     * [normalizedSentence] using Spanish phonetics and Damerau-Levenshtein distance.
     */
    fun matchesKeywordInSentence(
        normalizedSentence: String,
        rawKeyword: String
    ): KeywordSentenceMatch? {
        val sentenceTokens = TextNormalizer.tokenize(normalizedSentence)
        if (sentenceTokens.isEmpty()) return null
        val tokenPhonetics = sentenceTokens.map { TextNormalizer.toSpanishPhonetic(it) }
        return matchesKeywordInTokens(sentenceTokens, tokenPhonetics, rawKeyword)
    }

    private fun evaluateRule(
        normalizedMessage: String,
        sentenceTokens: List<String>,
        tokenPhonetics: List<String>,
        rule: ReplyRuleEntity
    ): KeywordSentenceMatch? {
        return when (rule.matchType) {
            MatchType.KEYWORDS_ANY -> {
                val terms = rule.keywords
                    .split(",", "\n", ";")
                    .map { normalize(it) }
                    .filter { it.isNotEmpty() }

                terms.firstNotNullOfOrNull { term ->
                    matchesKeywordInTokens(sentenceTokens, tokenPhonetics, term)
                }
            }

            MatchType.CONTAINS -> {
                val pattern = normalize(rule.keywords)
                if (pattern.isEmpty()) return null
                if (normalizedMessage.contains(pattern)) {
                    KeywordSentenceMatch(
                        keyword = pattern,
                        matchedTokens = listOf(pattern),
                        isExact = true,
                        detail = "\"$pattern\" (exacta)"
                    )
                } else {
                    matchesKeywordInTokens(sentenceTokens, tokenPhonetics, pattern)
                }
            }

            MatchType.EXACT -> {
                val pattern = normalize(rule.keywords)
                if (pattern.isEmpty()) return null
                if (normalizedMessage == pattern) {
                    KeywordSentenceMatch(
                        keyword = pattern,
                        matchedTokens = listOf(normalizedMessage),
                        isExact = true,
                        detail = "\"$pattern\" (exacta)"
                    )
                } else {
                    val incomingPhonetic = TextNormalizer.toSpanishPhoneticSentence(normalizedMessage)
                    val patternPhonetic = TextNormalizer.toSpanishPhoneticSentence(pattern)
                    if (patternPhonetic.isNotEmpty() && incomingPhonetic == patternPhonetic) {
                        KeywordSentenceMatch(
                            keyword = pattern,
                            matchedTokens = listOf(normalizedMessage),
                            isExact = false,
                            detail = "\"$normalizedMessage\" ≈ \"$pattern\""
                        )
                    } else {
                        null
                    }
                }
            }

            MatchType.FALLBACK -> {
                KeywordSentenceMatch(
                    keyword = "",
                    matchedTokens = emptyList(),
                    isExact = false,
                    detail = "Regla de respaldo (Fallback)"
                )
            }

            MatchType.MISSED_CALL -> null
        }
    }

    private fun matchesKeywordInTokens(
        sentenceTokens: List<String>,
        tokenPhonetics: List<String>,
        rawKeyword: String
    ): KeywordSentenceMatch? {
        val normalizedKw = normalize(rawKeyword)
        if (normalizedKw.isEmpty()) return null

        val kwWords = TextNormalizer.tokenize(normalizedKw)
        if (kwWords.isEmpty()) return null

        if (kwWords.size == 1) {
            val kw = kwWords[0]
            val match = findBestSingleTokenMatch(sentenceTokens, tokenPhonetics, kw) ?: return null
            val detail = if (match.isExact) {
                "\"${match.token}\" (exacta)"
            } else {
                "\"${match.token}\" ≈ \"$normalizedKw\""
            }
            return KeywordSentenceMatch(
                keyword = normalizedKw,
                matchedTokens = listOf(match.token),
                isExact = match.isExact,
                detail = detail
            )
        }

        val significantWords = if (kwWords.size >= 3) {
            kwWords.filter { word -> word.length > 2 || word !in spanishConnectors }
                .ifEmpty { kwWords }
        } else {
            kwWords
        }

        val usedIndices = HashSet<Int>(significantWords.size)
        val matchedIndices = ArrayList<Int>(significantWords.size)
        val matchedTokens = ArrayList<String>(significantWords.size)
        var allExact = true

        for (word in significantWords) {
            val match = findBestSingleTokenMatch(
                sentenceTokens = sentenceTokens,
                tokenPhonetics = tokenPhonetics,
                keywordWord = word,
                excludedIndices = usedIndices
            ) ?: return null

            usedIndices.add(match.index)
            matchedIndices.add(match.index)
            matchedTokens.add(match.token)
            if (!match.isExact) {
                allExact = false
            }
        }

        val isContiguous = matchedIndices.zipWithNext().all { (a, b) -> b == a + 1 }
        val detail = if (allExact && isContiguous && matchedTokens.joinToString(" ") == normalizedKw) {
            "\"$normalizedKw\" (exacta)"
        } else {
            val tokensDisplay = matchedTokens.joinToString(" + ") { "\"$it\"" }
            "$tokensDisplay ≈ \"$normalizedKw\""
        }

        return KeywordSentenceMatch(
            keyword = normalizedKw,
            matchedTokens = matchedTokens,
            isExact = allExact && isContiguous,
            detail = detail
        )
    }

    private data class SingleTokenMatch(
        val index: Int,
        val token: String,
        val isExact: Boolean,
        val score: Int // 0 = exact, 1 = phonetic exact, 2 = fuzzy dist 1, 3 = fuzzy dist 2
    )

    private fun findBestSingleTokenMatch(
        sentenceTokens: List<String>,
        tokenPhonetics: List<String>,
        keywordWord: String,
        excludedIndices: Set<Int> = emptySet()
    ): SingleTokenMatch? {
        val kwLen = keywordWord.length
        val kwPhonetic = TextNormalizer.toSpanishPhonetic(keywordWord)

        var best: SingleTokenMatch? = null

        for (i in sentenceTokens.indices) {
            if (i in excludedIndices) continue
            val token = sentenceTokens[i]
            val tokenPhonetic = tokenPhonetics[i]

            if (token == keywordWord) {
                return SingleTokenMatch(index = i, token = token, isExact = true, score = 0)
            }

            val candidateScore: Int? = when {
                kwLen <= 2 -> null

                kwLen == 3 -> {
                    if (kwPhonetic.length >= 2 && tokenPhonetic == kwPhonetic) 1 else null
                }

                kwLen in 4..7 -> {
                    when {
                        kwPhonetic.isNotEmpty() && tokenPhonetic == kwPhonetic -> 1
                        FuzzyMatcher.isWithinDistance(token, keywordWord, 1) -> 2
                        kwPhonetic.length >= 4 && tokenPhonetic.length >= 4 &&
                            FuzzyMatcher.isWithinDistance(tokenPhonetic, kwPhonetic, 1) -> 2
                        else -> null
                    }
                }

                else -> { // kwLen >= 8
                    when {
                        kwPhonetic.isNotEmpty() && tokenPhonetic == kwPhonetic -> 1
                        FuzzyMatcher.isWithinDistance(token, keywordWord, 1) -> 2
                        kwPhonetic.length >= 4 && tokenPhonetic.length >= 4 &&
                            FuzzyMatcher.isWithinDistance(tokenPhonetic, kwPhonetic, 1) -> 2
                        FuzzyMatcher.isWithinDistance(token, keywordWord, 2) -> 3
                        kwPhonetic.length >= 4 && tokenPhonetic.length >= 4 &&
                            FuzzyMatcher.isWithinDistance(tokenPhonetic, kwPhonetic, 2) -> 3
                        else -> null
                    }
                }
            }

            if (candidateScore != null && (best == null || candidateScore < best.score)) {
                best = SingleTokenMatch(
                    index = i,
                    token = token,
                    isExact = false,
                    score = candidateScore
                )
            }
        }

        return best
    }
}
