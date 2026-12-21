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
    return exportTranscriptCues(buildTranscriptCues(wordsJson, maxWordsPerLine, transcriptOverride, fallbackDurationMs))
}

data class TranscriptCue(val text: String, val startMs: Long, val endMs: Long, val speaker: Int?)

fun buildTranscriptCues(
    wordsJson: String,
    maxWordsPerLine: Int,
    transcriptOverride: String? = null,
    fallbackDurationMs: Long? = null
): List<TranscriptCue> {
    val timedWords = parseDeepgramWords(wordsJson)
    val text = transcriptOverride?.trim()?.takeIf { it.isNotEmpty() }
    val words = if (text != null) {
        if (timedWords.isNotEmpty()) alignTextToWordTimings(text, timedWords)
        else distributeFallbackTimings(text, fallbackDurationMs)
    } else timedWords
    if (words.isEmpty()) return emptyList()
    val limit = maxWordsPerLine.coerceIn(1, 20)
    val groups = mutableListOf<List<TranscriptWord>>()
    var pending = mutableListOf<TranscriptWord>()
    words.forEach { word ->
        if (pending.isNotEmpty() && pending.last().speaker != word.speaker) {
            groups.add(pending)
            pending = mutableListOf()
        }
        pending.add(word)
        if (pending.size >= limit || hasStrongSentenceEnding(word.text)) {
            groups.add(pending.toList())
            pending = mutableListOf()
        }
    }
    if (pending.isNotEmpty()) groups.add(pending)
    return groups.map { group ->
        val start = (group.first().start * 1000).roundToLong()
        val end = (group.last().end * 1000).roundToLong().coerceAtLeast(start + 1)
        TranscriptCue(group.joinToString(" ") { it.text }, start, end, group.first().speaker)
    }
}

fun exportTranscriptCues(cues: List<TranscriptCue>): String =
    cues.mapIndexed { index, cue ->
        "${index + 1}\n${formatTranscriptTime(cue.startMs)} --> ${formatTranscriptTime(cue.endMs)}\n${cue.text}"
    }.joinToString("\n\n")

/** In a pause without a caption there is no active line. */
fun activeTranscriptCue(cues: List<TranscriptCue>, positionMs: Long): Int {
    var left = 0
    var right = cues.lastIndex
    var candidate = -1
    while (left <= right) {
        val mid = (left + right) ushr 1
        if (cues[mid].startMs <= positionMs) {
            candidate = mid
            left = mid + 1
        } else right = mid - 1
    }
    return candidate.takeIf { it >= 0 && positionMs < cues[it].endMs } ?: -1
}

fun updateCueTiming(cues: List<TranscriptCue>, index: Int, start: Long, end: Long, durationMs: Long?): List<TranscriptCue>? {
    val cue = cues.getOrNull(index) ?: return null
    if (start < 0 || start >= end || (durationMs != null && end > durationMs)) return null
    if (start < (cues.getOrNull(index - 1)?.endMs ?: 0L)) return null
    if (end > (cues.getOrNull(index + 1)?.startMs ?: Long.MAX_VALUE)) return null
    return cues.toMutableList().also { it[index] = cue.copy(startMs = start, endMs = end) }
}

fun parseTranscriptTime(text: String): Long? {
    val normalized = text.trim().map {
        val digit = Character.digit(it, 10)
        if (digit >= 0) ('0'.code + digit).toChar() else it
    }.joinToString("").replace('٫', '.').replace(',', '.').replace('،', '.')
    val parts = normalized.split(':')
    if (parts.size != 3 || !parts[0].matches(Regex("[0-9]{1,6}")) ||
        !parts[1].matches(Regex("[0-5][0-9]")) || !parts[2].matches(Regex("[0-5][0-9]\\.[0-9]{3}"))
    ) return null
    val secondsAndMillis = parts[2].split('.')
    return parts[0].toLong() * 3_600_000 + parts[1].toLong() * 60_000 +
        secondsAndMillis[0].toLong() * 1000 + secondsAndMillis[1].toLong()
}

/** Keeps the original word-level time span order while exporting the saved edited wording. */
private fun alignTextToWordTimings(text: String, timedWords: List<TranscriptWord>): List<TranscriptWord> {
    if (timedWords.isEmpty()) return emptyList()
    val tokens = Regex("\\S+").findAll(text).map { it.value }.toList()
    if (tokens.isEmpty()) return emptyList()
    if (tokens.size == timedWords.size) return timedWords.mapIndexed { index, word -> word.copy(text = tokens[index]) }
    return tokens.mapIndexed { index, token ->
        val firstTimingIndex = (index.toLong() * timedWords.size / tokens.size).toInt().coerceIn(timedWords.indices)
        val nextTimingBoundary = ((index + 1L) * timedWords.size / tokens.size).toInt()
        val lastTimingIndex = (nextTimingBoundary - 1).coerceAtLeast(firstTimingIndex).coerceIn(timedWords.indices)
        TranscriptWord(token, timedWords[firstTimingIndex].start, timedWords[lastTimingIndex].end, timedWords[firstTimingIndex].speaker)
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

private data class TranscriptWord(val text: String, val start: Double, val end: Double, val speaker: Int? = null)

private fun parseDeepgramWords(raw: String): List<TranscriptWord> {
    val array = runCatching { JSONArray(raw) }.getOrNull() ?: run {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyList()
        when {
            root.has("words") -> root.optJSONArray("words")
            root.optJSONObject("results")?.optJSONArray("words") != null -> root.optJSONObject("results")?.optJSONArray("words")
            else -> root.optJSONObject("results")?.optJSONArray("channels")?.optJSONObject(0)
                ?.optJSONArray("alternatives")?.optJSONObject(0)?.optJSONArray("words")
                ?: root.optJSONArray("words")
        }
    } ?: return emptyList()
    return (0 until array.length()).mapNotNull { i ->
        val item = array.optJSONObject(i) ?: return@mapNotNull null
        val text = item.optString("punctuated_word").takeIf { it.isNotBlank() && it != "null" }
            ?: item.optString("word").takeIf { it.isNotBlank() && it != "null" }
            ?: return@mapNotNull null
        val start = item.optDouble("start", Double.NaN)
        val end = item.optDouble("end", Double.NaN)
        if (!start.isFinite() || !end.isFinite() || start < 0.0) null
        else TranscriptWord(text, start, end.coerceAtLeast(start), item.optInt("speaker", -1).takeIf { it >= 0 })
    }
}

private fun hasStrongSentenceEnding(text: String): Boolean =
    text.trimEnd().lastOrNull()?.let { it in setOf('.', '?', '!', '؟', '۔', '！', '？', '｡') } == true

fun formatTranscriptTime(millis: Long): String {
    val hours = millis / 3_600_000
    val minutes = (millis % 3_600_000) / 60_000
    val secs = (millis % 60_000) / 1_000
    val remainder = millis % 1_000
    return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, secs, remainder)
}
