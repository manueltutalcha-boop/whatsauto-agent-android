package com.whatsauto.agent.domain

import com.whatsauto.agent.data.local.MatchType
import com.whatsauto.agent.data.local.ReplyRuleEntity
import java.text.Normalizer
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class MatchResult(
    val rule: ReplyRuleEntity,
    val renderedReply: String,
    val matchedKeyword: String?,
    val normalizedIncoming: String
)

enum class CallNotificationKind {
    MISSED_CALL,
    ACTIVE_OR_INCOMING_CALL,
    NOT_A_CALL
}

class RuleMatcherEngine {

    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val nonAlphanumericRegex = Regex("[^a-z0-9\\s]")
    private val multiWhitespaceRegex = Regex("\\s+")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault())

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

    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        val withoutDiacritics = combiningMarksRegex.replace(decomposed, "")
        val lower = withoutDiacritics.lowercase(Locale.ROOT)
        val cleaned = nonAlphanumericRegex.replace(lower, " ")
        return multiWhitespaceRegex.replace(cleaned, " ").trim()
    }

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
            normalizedIncoming = "llamada perdida"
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

        val orderedActiveRules = rules
            .filter { it.isEnabled && it.matchType != MatchType.MISSED_CALL }
            .sortedWith(
                compareBy<ReplyRuleEntity> { it.priority }
                    .thenBy { if (it.matchType == MatchType.FALLBACK) 1 else 0 }
                    .thenBy { it.id }
            )

        for (rule in orderedActiveRules) {
            val matchedTerm = evaluateRule(normalizedIncoming, rule)
            if (matchedTerm != null) {
                val rendered = renderTemplate(rule.replyTemplate, senderName, now)
                return MatchResult(
                    rule = rule,
                    renderedReply = rendered,
                    matchedKeyword = matchedTerm.ifEmpty { null },
                    normalizedIncoming = normalizedIncoming
                )
            }
        }
        return null
    }

    private fun evaluateRule(normalizedMessage: String, rule: ReplyRuleEntity): String? {
        return when (rule.matchType) {
            MatchType.KEYWORDS_ANY -> {
                val terms = rule.keywords
                    .split(",", "\n", ";")
                    .map { normalize(it) }
                    .filter { it.isNotEmpty() }

                terms.firstOrNull { term ->
                    val boundaryPattern = Regex("(?:^| )${Regex.escape(term)}(?:$| )")
                    boundaryPattern.containsMatchIn(normalizedMessage)
                }
            }

            MatchType.CONTAINS -> {
                val pattern = normalize(rule.keywords)
                if (pattern.isNotEmpty() && normalizedMessage.contains(pattern)) {
                    pattern
                } else {
                    null
                }
            }

            MatchType.EXACT -> {
                val pattern = normalize(rule.keywords)
                if (pattern.isNotEmpty() && normalizedMessage == pattern) {
                    pattern
                } else {
                    null
                }
            }

            MatchType.FALLBACK -> ""

            MatchType.MISSED_CALL -> null
        }
    }
}
