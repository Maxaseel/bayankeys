package com.example.data.remote

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToLong

/** Convert Deepgram word-level results into SubRip captions. */
fun buildTranscriptSrt(
    wordsJson: String,
    maxWordsPerLine: Int,
    transcriptOverride: String? = null,
    fallbackDurationMs: Long? = null
): String {
    val timedWords = parseDeepgramWords(wordsJson)
    val text = transcriptOverride?.trim()?.takeIf { it.isNotEmpty() }
    val words = if (text != null) {
        if (timedWords.isNotEmpty()) alignTextToWordTimings(text, timedWords)
        else distributeFallbackTimings(text, fallbackDurationMs)
    } else timedWords
    if (words.isEmpty()) return ""
    val limit = maxWordsPerLine.coerceIn(1, 20)
    val groups = mutableListOf<List<TranscriptWord>>()
    var pending = mutableListOf<TranscriptWord>()
    words.forEach { word ->
        pending.add(word)
        if (pending.size >= limit || hasStrongSentenceEnding(word.text)) {
            groups.add(pending.toList())
            pending = mutableListOf()
        }
    }
    if (pending.isNotEmpty()) groups.add(pending)
    return groups.mapIndexed { index, group ->
        val start = formatSrtTime(group.first().start)
        val end = formatSrtTime(group.last().end.coerceAtLeast(group.first().start))
        "${index + 1}\n$start --> $end\n${group.joinToString(" ") { it.text }}"
    }.joinToString("\n\n")
}

/** Keeps the original word-level time span order while exporting the saved edited wording. */
private fun alignTextToWordTimings(text: String, timedWords: List<TranscriptWord>): List<TranscriptWord> {
    if (timedWords.isEmpty()) return emptyList()
    val tokens = Regex("\\S+").findAll(text).map { it.value }.toList()
    if (tokens.isEmpty()) return emptyList()
    return tokens.mapIndexed { index, token ->
        val firstTimingIndex = (index.toLong() * timedWords.size / tokens.size).toInt().coerceIn(timedWords.indices)
        val nextTimingBoundary = ((index + 1L) * timedWords.size / tokens.size).toInt()
        val lastTimingIndex = (nextTimingBoundary - 1).coerceAtLeast(firstTimingIndex).coerceIn(timedWords.indices)
        TranscriptWord(token, timedWords[firstTimingIndex].start, timedWords[lastTimingIndex].end)
    }
}

/** Estimate monotonically increasing word spans when an API response omits detailed word timings. */
private fun distributeFallbackTimings(text: String, durationMs: Long?): List<TranscriptWord> {
    val tokens = Regex("\\S+").findAll(text).map { it.value }.toList()
    if (tokens.isEmpty()) return emptyList()
    val durationSeconds = durationMs?.takeIf { it > 0L }?.div(1000.0)
        ?: (tokens.size * 0.38)
    return tokens.mapIndexed { index, token ->
        val start = durationSeconds * index / tokens.size
        val end = durationSeconds * (index + 1) / tokens.size
        TranscriptWord(token, start, end)
    }
}

private data class TranscriptWord(val text: String, val start: Double, val end: Double)

private fun parseDeepgramWords(raw: String): List<TranscriptWord> {
    val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyList()
    val array = when {
        root.has("words") -> root.optJSONArray("words")
        root.optJSONObject("results")?.optJSONArray("words") != null -> root.optJSONObject("results")?.optJSONArray("words")
        else -> root.optJSONObject("results")?.optJSONArray("channels")?.optJSONObject(0)
            ?.optJSONArray("alternatives")?.optJSONObject(0)?.optJSONArray("words")
            ?: root.optJSONArray("words")
    } ?: return emptyList()
    return (0 until array.length()).mapNotNull { i ->
        val item = array.optJSONObject(i) ?: return@mapNotNull null
        val text = item.optString("punctuated_word").takeIf { it.isNotBlank() && it != "null" }
            ?: item.optString("word").takeIf { it.isNotBlank() && it != "null" }
            ?: return@mapNotNull null
        val start = item.optDouble("start", Double.NaN)
        val end = item.optDouble("end", Double.NaN)
        if (!start.isFinite() || !end.isFinite() || start < 0.0) null
        else TranscriptWord(text, start, end.coerceAtLeast(start))
    }
}

private fun hasStrongSentenceEnding(text: String): Boolean =
    text.trimEnd().lastOrNull()?.let { it in setOf('.', '?', '!', '؟', '۔', '！', '？', '｡') } == true

private fun formatSrtTime(seconds: Double): String {
    val millis = (seconds.coerceAtLeast(0.0) * 1000.0).roundToLong().coerceAtLeast(0L)
    val hours = millis / 3_600_000
    val minutes = (millis % 3_600_000) / 60_000
    val secs = (millis % 60_000) / 1_000
    val remainder = millis % 1_000
    return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, secs, remainder)
}
