package com.whatsauto.agent.domain

import kotlin.math.abs
import kotlin.math.min

object FuzzyMatcher {

    /**
     * Computes the Optimal String Alignment (Damerau-Levenshtein) distance between [a] and [b],
     * counting insertions, deletions, substitutions, and adjacent transpositions (e.g. "preico" vs "precio" = 1).
     */
    fun damerauLevenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        val lenA = a.length
        val lenB = b.length
        if (lenA == 0) return lenB
        if (lenB == 0) return lenA

        var prevPrev = IntArray(lenB + 1)
        var prev = IntArray(lenB + 1) { it }
        var curr = IntArray(lenB + 1)

        for (i in 1..lenA) {
            curr[0] = i
            val charA = a[i - 1]
            for (j in 1..lenB) {
                val charB = b[j - 1]
                val cost = if (charA == charB) 0 else 1

                var best = min(
                    min(prev[j] + 1, curr[j - 1] + 1),
                    prev[j - 1] + cost
                )

                if (i > 1 && j > 1 && charA == b[j - 2] && a[i - 2] == charB) {
                    best = min(best, prevPrev[j - 2] + 1)
                }

                curr[j] = best
            }
            val tmp = prevPrev
            prevPrev = prev
            prev = curr
            curr = tmp
        }

        return prev[lenB]
    }

    /**
     * Fast bounded check that exits early when length difference already exceeds [maxDistance].
     */
    fun isWithinDistance(a: String, b: String, maxDistance: Int): Boolean {
        if (maxDistance < 0) return false
        if (a == b) return true
        if (maxDistance == 0) return false
        if (abs(a.length - b.length) > maxDistance) return false
        return damerauLevenshteinDistance(a, b) <= maxDistance
    }
}
