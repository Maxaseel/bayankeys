package com.example.ime

/**
 * The word and sentence context immediately surrounding the editor cursor.
 * The editor may return the word split between text before and after the cursor.
 */
data class CursorWordContext(
    val prefix: String,
    val suffix: String,
    val wordsBeforeCurrentWord: List<String>,
) {
    val currentWord: String get() = prefix + suffix
    val query: String get() = prefix

    companion object {
        private val tokenRegex = Regex("[\\p{L}\\p{M}\\p{N}]+")

        fun from(beforeCursor: String, afterCursor: String): CursorWordContext {
            val prefixStart = beforeCursor.indexOfLast { !isTokenChar(it) } + 1
            val prefix = beforeCursor.substring(prefixStart)

            var suffixEnd = 0
            while (suffixEnd < afterCursor.length && isTokenChar(afterCursor[suffixEnd])) {
                suffixEnd++
            }
            val cursorFollowsSeparator = beforeCursor.lastOrNull()?.let { !isTokenChar(it) } == true
            val suffix = if (cursorFollowsSeparator) "" else afterCursor.substring(0, suffixEnd)
            val sentenceBeforeWord = beforeCursor.substring(0, prefixStart)
            val wordsBefore = tokenRegex.findAll(sentenceBeforeWord).map { it.value }.toList()
            return CursorWordContext(prefix, suffix, wordsBefore)
        }

        private fun isTokenChar(char: Char): Boolean =
            char.isLetterOrDigit() || char.category in setOf(
                CharCategory.NON_SPACING_MARK,
                CharCategory.COMBINING_SPACING_MARK,
                CharCategory.ENCLOSING_MARK,
            )
    }
}
