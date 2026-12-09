package com.example.ui

/** Builds a continuation request that resumes after the exact last character received by the user. */
internal fun buildChatContinuationPrompt(context: String, previousAnswer: String): String = buildString {
    if (context.isNotBlank()) {
        append(context)
        append("\n\n")
    }
    append("استكمال لرد سابق انقطع بسبب حد التوليد. النص بين العلامتين هو المقطع الأخير الذي وصل للمستخدم؛ تابع مباشرة من بعد آخر محرف فيه وأخرج التكملة فقط. لا تعِد أي كلمة أو سطر أو وسم أو شيفرة من نهايته، ولا تضف عبارة انتقال أو فاصل. إذا انتهى داخل سطر أو وسم XML/HTML أو كتلة كود مفتوحة، فتابع من موضع القطع داخل البنية نفسها دون إعادة فتحها أو بدء كتلة/عنصر جديد. حافظ على تسلسل الملف أو النص الأصلي.\n")
    append("<<<BEGIN_PREVIOUS_RESPONSE>>>\n")
    append(previousAnswer.takeLast(MAX_CONTINUATION_CONTEXT_CHARS))
    append("\n<<<END_PREVIOUS_RESPONSE>>>\n")
    append("أكمل الآن من نقطة التوقف الفعلية فقط:")
}

private const val MAX_CONTINUATION_CONTEXT_CHARS = 12_000
private const val MAX_CONTINUATION_OVERLAP_TOKENS = 64
private val continuationTokenPattern = Regex("\\S+")

/** Appends continuation output to the same visible response, dropping a repeated suffix/prefix overlap. */
internal fun mergeChatContinuation(original: String, continuation: String): String {
    if (original.isEmpty() || continuation.isEmpty()) return original + continuation

    val originalSuffix = original.substring(startOfLastTokens(original, MAX_CONTINUATION_OVERLAP_TOKENS))
    val continuationPrefix = continuation.substring(0, endOfFirstTokens(continuation, MAX_CONTINUATION_OVERLAP_TOKENS))
    val originalTokens = continuationTokenPattern.findAll(originalSuffix).toList()
    val continuationTokens = continuationTokenPattern.findAll(continuationPrefix).toList()
    val maxOverlap = minOf(originalTokens.size, continuationTokens.size)
    var overlap = 0
    for (size in maxOverlap downTo 1) {
        val suffix = originalTokens.takeLast(size)
        val prefix = continuationTokens.take(size)
        if (size == 1 && normalizeOverlapToken(suffix.single().value).length < 4 &&
            suffix.single().value != prefix.single().value &&
            !isStructuralOverlapToken(suffix.single().value, prefix.single().value)
        ) continue
        val matches = suffix.indices.all { index ->
            val oldWord = normalizeOverlapToken(suffix[index].value)
            val newWord = normalizeOverlapToken(prefix[index].value)
            (oldWord.isNotEmpty() && oldWord == newWord) ||
                isStructuralOverlapToken(suffix[index].value, prefix[index].value)
        }
        if (matches) {
            overlap = size
            break
        }
    }
    if (overlap == 0) {
        val structuralOverlap = findStructuralCharacterOverlap(original, continuation)
        return original + continuation.substring(structuralOverlap)
    }

    val remainderStart = continuationTokens[overlap - 1].range.last + 1
    return original + continuation.substring(remainderStart)
}

private fun startOfLastTokens(text: String, maxTokens: Int): Int {
    var index = text.lastIndex
    var tokenCount = 0
    var insideToken = false
    while (index >= 0) {
        val character = text[index]
        if (character.isWhitespace()) {
            insideToken = false
        } else if (!insideToken) {
            tokenCount++
            if (tokenCount > maxTokens) return index + 1
            insideToken = true
        }
        index--
    }
    return 0
}

private fun endOfFirstTokens(text: String, maxTokens: Int): Int {
    var index = 0
    var tokenCount = 0
    var insideToken = false
    while (index < text.length) {
        val character = text[index]
        if (character.isWhitespace()) {
            insideToken = false
        } else if (!insideToken) {
            tokenCount++
            if (tokenCount > maxTokens) return index
            insideToken = true
        }
        index++
    }
    return text.length
}

private fun normalizeOverlapToken(token: String): String =
    token.trim { !it.isLetterOrDigit() }.lowercase()

private fun isStructuralOverlapToken(previous: String, next: String): Boolean =
    previous == next && previous.isNotEmpty() && previous.all { !it.isLetterOrDigit() }

private fun findStructuralCharacterOverlap(original: String, continuation: String): Int {
    val maxOverlap = minOf(original.length, continuation.length, 256)
    for (size in maxOverlap downTo 3) {
        if (original.regionMatches(original.length - size, continuation, 0, size) &&
            original.substring(original.length - size).any { it in "<>/{}`[]()" }
        ) return size
    }
    return 0
}
