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

private fun normalizeOverlapToken(token: String): String =
    token.trim { !it.isLetterOrDigit() }.lowercase()

private fun isStructuralOverlapToken(previous: String, next: String): Boolean =
    previous == next && previous.isNotEmpty() && previous.all { !it.isLetterOrDigit() }

private fun findStructuralCharacterOverlap(original: String, continuation: String): Int {
    val maxOverlap = minOf(original.length, continuation.length, 256)
    for (size in maxOverlap downTo 3) {
        if (original.regionMatches(original.length - size, continuation, 0, size) &&
            original.takeLast(size).any { it in "<>/{}`[]()" }
        ) return size
    }
    return 0
}
