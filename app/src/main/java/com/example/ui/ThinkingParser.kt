package com.example.ui

/** Parsed assistant content; [isThinking] remains true while an open reasoning block streams. */
data class ParsedAssistantText(
    val thinking: String = "",
    val answer: String = "",
    val isThinking: Boolean = false
)

/**
 * Extracts model reasoning from explicit XML-style tags or common plain-text headers.
 * It is safe to call for every streaming prefix: incomplete headers are withheld rather
 * than briefly leaking into the visible answer body.
 */
object ThinkingParser {
    private val textHeader = Regex("(?im)^[ \\t]*(Thinking Process|Thought|Reasoning)\\s*:")
    private val finalHeader = Regex("(?im)^[ \\t]*(?:Final(?: Answer)?|Answer|Response)\\s*:")
    private val xmlOpen = Regex("(?i)<think>")
    private val xmlOpenPrefix = "<think>"
    private val textHeaders = listOf("Thinking Process:", "Thought:", "Reasoning:")

    fun parse(text: String): ParsedAssistantText {
        val openTag = xmlOpen.find(text)
        if (openTag != null) {
            val closeIndex = text.indexOf("</think>", openTag.range.last + 1, ignoreCase = true)
            if (closeIndex < 0) {
                val contentStart = openTag.range.last + 1
                return ParsedAssistantText(
                    thinking = text.substring(contentStart).trim(),
                    answer = text.substring(0, openTag.range.first).trim(),
                    isThinking = true
                )
            }
            val contentStart = openTag.range.last + 1
            val thought = text.substring(contentStart, closeIndex).trim()
            val after = text.substring(closeIndex + "</think>".length).trim()
            return ParsedAssistantText(thought, joinAnswer(text.substring(0, openTag.range.first), after), false)
        }

        val header = textHeader.find(text)
        if (header != null) {
            val finalStart = finalHeader.find(text, header.range.last + 1)
            val thoughtEnd = finalStart?.range?.first ?: text.length
            val thought = text.substring(header.range.last + 1, thoughtEnd).trim()
            val answer = finalStart?.let { text.substring(it.range.last + 1).trim() }.orEmpty()
            return ParsedAssistantText(thought, answer, finalStart == null)
        }

        val leadingTrimmed = text.trimStart()
        if (isPartialHeader(leadingTrimmed)) {
            // Keep any unrelated preceding whitespace, but do not show a partial label.
            return ParsedAssistantText(answer = "", isThinking = true)
        }
        val tagStart = text.lastIndexOf('<')
        if (tagStart >= 0 && xmlOpenPrefix.startsWith(text.substring(tagStart), ignoreCase = true)) {
            return ParsedAssistantText(answer = text.substring(0, tagStart).trim(), isThinking = true)
        }
        return ParsedAssistantText(answer = text.trim())
    }

    private fun isPartialHeader(prefix: String): Boolean {
        if (prefix.isEmpty()) return false
        return textHeaders.any { header ->
            header.startsWith(prefix, ignoreCase = true) ||
                (prefix.startsWith(header.substringBefore(':'), ignoreCase = true) &&
                    prefix.substringAfter(header.substringBefore(':'), "").all(Char::isWhitespace))
        }
    }

    private fun joinAnswer(before: String, after: String): String =
        listOf(before.trim(), after.trim()).filter { it.isNotEmpty() }.joinToString("\n\n")
}
