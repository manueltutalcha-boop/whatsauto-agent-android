package com.whatsauto.agent.domain

import java.text.Normalizer
import java.util.Locale

object TextNormalizer {

    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val nonAlphanumericRegex = Regex("[^a-z0-9\\s]")
    private val multiWhitespaceRegex = Regex("\\s+")
    private val stretchedCharsRegex = Regex("([a-z])\\1{2,}")
    private val anyRepeatedCharRegex = Regex("(.)\\1+")

    private const val CH_PLACEHOLDER = "\u0001"

    /**
     * Normalizes incoming text or keywords:
     * 1. Lowercase and remove diacritics (NFD).
     * 2. Replace punctuation, line breaks, and emojis with single spaces.
     * 3. Collapse stretched letters (e.g. "holaaaaa" -> "hola", "buenaaas" -> "buenas").
     */
    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        val withoutDiacritics = combiningMarksRegex.replace(decomposed, "")
        val lower = withoutDiacritics.lowercase(Locale.ROOT)
        val cleaned = nonAlphanumericRegex.replace(lower, " ")
        val collapsedWhitespace = multiWhitespaceRegex.replace(cleaned, " ").trim()
        if (collapsedWhitespace.isEmpty()) return ""
        return collapseStretchedLetters(collapsedWhitespace)
    }

    /**
     * Collapses excessively repeated letters (3 or more identical letters in a row -> 1),
     * preserving valid double letters such as "ll", "rr", "cc", and "ss" in English call labels.
     */
    fun collapseStretchedLetters(text: String): String {
        if (text.length < 3) return text
        return stretchedCharsRegex.replace(text, "$1")
    }

    /**
     * Splits normalized text into individual word tokens.
     */
    fun tokenize(normalizedText: String): List<String> {
        if (normalizedText.isBlank()) return emptyList()
        return normalizedText.split(" ").filter { it.isNotEmpty() }
    }

    /**
     * Generates a Spanish/LATAM phonetic key for an already-normalized or raw word
     * to unify frequent spelling mistakes (h muda, v/b, z/s/ce/ci, qu/c/k, ll/y, ge/gi/j, nb/np, w/b).
     */
    fun toSpanishPhonetic(word: String): String {
        val base = normalize(word).replace(" ", "")
        if (base.isEmpty()) return ""

        var s = base
        // Protect "ch" before removing silent "h" and mapping "c" -> "k"
        s = s.replace("ch", CH_PLACEHOLDER)
        // Silent "h"
        s = s.replace("h", "")
        // "ll" -> "y" before collapsing repeated characters
        s = s.replace("ll", "y")
        // "qu" -> "k"
        s = s.replace("qu", "k")
        // Soft "c" before e/i -> s
        s = s.replace("ce", "se").replace("ci", "si")
        // Hard "c" (before a, o, u, consonant, or end of word) -> k
        s = s.replace("c", "k")
        // "z" -> "s"
        s = s.replace("z", "s")
        // Soft "g" before e/i -> j
        s = s.replace("ge", "je").replace("gi", "ji")
        // "v" and "w" -> "b"
        s = s.replace("v", "b").replace("w", "b")
        // Spanish nasal assimilation: nb -> mb, np -> mp
        s = s.replace("nb", "mb").replace("np", "mp")
        // Collapse resulting double consonants/vowels (ss -> s, bb -> b, kk -> k, rr -> r, aa -> a, etc.)
        s = anyRepeatedCharRegex.replace(s, "$1")
        // Restore "ch"
        s = s.replace(CH_PLACEHOLDER, "ch")
        return s
    }

    /**
     * Converts an entire sentence into space-separated Spanish phonetic keys.
     */
    fun toSpanishPhoneticSentence(input: String): String {
        val normalized = normalize(input)
        if (normalized.isEmpty()) return ""
        return tokenize(normalized)
            .map { toSpanishPhonetic(it) }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
    }
}
