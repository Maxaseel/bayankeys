package com.example.ui

/** Appends continuation output to the same visible response, dropping a repeated suffix/prefix overlap. */
internal fun mergeChatContinuation(original: String, continuation: String): String {
    if (original.isEmpty() || continuation.isEmpty()) return original + continuation

    val originalTokens = Regex("\\S+").findAll(original).toList()
    val continuationTokens = Regex("\\S+").findAll(continuation).toList()
    val maxOverlap = minOf(originalTokens.size, continuationTokens.size, 64)
    var overlap = 0
    for (size in maxOverlap downTo 1) {
        val suffix = originalTokens.takeLast(size)
        val prefix = continuationTokens.take(size)
        if (size == 1 && normalizeOverlapToken(suffix.single().value).length < 4) continue
        val matches = suffix.indices.all { index ->
            val oldWord = normalizeOverlapToken(suffix[index].value)
            val newWord = normalizeOverlapToken(prefix[index].value)
            oldWord.isNotEmpty() && oldWord == newWord
        }
        if (matches) {
            overlap = size
            break
        }
    }
    if (overlap == 0) return original + continuation

    val remainderStart = continuationTokens[overlap - 1].range.last + 1
    return original + continuation.substring(remainderStart)
}

private fun normalizeOverlapToken(token: String): String =
    token.trim { !it.isLetterOrDigit() }.lowercase()
