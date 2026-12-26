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

class RuleMatcherEngine {

    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val nonAlphanumericRegex = Regex("[^a-z0-9\\s]")
    private val multiWhitespaceRegex = Regex("\\s+")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault())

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

    fun findMatch(
        incomingMessage: String,
        senderName: String,
        rules: List<ReplyRuleEntity>,
        now: LocalDateTime = LocalDateTime.now()
    ): MatchResult? {
        val normalizedIncoming = normalize(incomingMessage)
        if (normalizedIncoming.isEmpty()) return null

        val orderedActiveRules = rules
            .filter { it.isEnabled }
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
        }
    }
}
