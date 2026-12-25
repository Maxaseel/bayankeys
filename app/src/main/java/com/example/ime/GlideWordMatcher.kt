package com.example.ime

import kotlin.math.abs
import kotlin.math.max

/** Ranks local dictionary words against the ordered keys crossed by a glide. */
internal object GlideWordMatcher {
    fun rank(path: String, words: List<Pair<String, Int>>, normalize: (String) -> String): List<String> {
        val trace = collapse(path).take(64)
        if (trace.length < 2) return emptyList()
        return words.asSequence().mapNotNull { (word, frequency) ->
            val candidate = collapse(normalize(word))
            if (candidate.length < 2 || candidate.first() != trace.first() || candidate.last() != trace.last() ||
                abs(candidate.length - trace.length) > max(2, trace.length / 2)
            ) return@mapNotNull null
            val distance = distance(trace, candidate)
            if (distance > max(1, max(trace.length, candidate.length) / 3)) null
            else Triple(word, distance, frequency)
        }.sortedWith(compareBy<Triple<String, Int, Int>> { it.second }.thenByDescending { it.third })
            .map { it.first }.distinct().take(4).toList()
    }

    private fun collapse(value: String) = buildString {
        value.forEach { if (isEmpty() || last() != it) append(it) }
    }

    private fun distance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val row = IntArray(b.length + 1)
            row[0] = i + 1
            for (j in b.indices) {
                row[j + 1] = minOf(row[j] + 1, previous[j + 1] + 1,
                    previous[j] + if (a[i] == b[j]) 0 else 1)
            }
            previous = row
        }
        return previous[b.length]
    }
}
