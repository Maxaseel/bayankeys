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
    private val xmlOpen = Regex("(?i)<think\\s*>")
    private val xmlClose = Regex("(?i)</think\\s*>")
    private val xmlOpenPrefix = "<think"
    private val textHeaders = listOf("Thinking Process:", "Thought:", "Reasoning:")

    fun parse(text: String): ParsedAssistantText {
        val firstOpenTag = xmlOpen.find(text)
        if (firstOpenTag != null) {
            val answer = StringBuilder()
            val thoughts = mutableListOf<String>()
            var searchFrom = 0
            var answerEnd = 0
            var isThinking = false

            while (true) {
                val openTag = xmlOpen.find(text, searchFrom) ?: break
                appendAnswerSegment(answer, text.substring(answerEnd, openTag.range.first))
                val contentStart = openTag.range.last + 1
                val closeTag = xmlClose.find(text, contentStart)
                if (closeTag == null) {
                    thoughts += text.substring(contentStart).trim()
                    isThinking = true
                    answerEnd = text.length
                    break
                }

                thoughts += text.substring(contentStart, closeTag.range.first).trim()
                answerEnd = closeTag.range.last + 1
                searchFrom = answerEnd
            }

            if (!isThinking) {
                val trailing = text.substring(answerEnd)
                val partialTagStart = partialOpenTagStart(trailing)
                if (partialTagStart == null) {
                    appendAnswerSegment(answer, trailing)
                } else {
                    appendAnswerSegment(answer, trailing.substring(0, partialTagStart))
                    isThinking = true
                }
            }
            return ParsedAssistantText(
                thinking = thoughts.filter { it.isNotBlank() }.joinToString("\n\n"),
                answer = normalizeAnswerSpacing(answer.toString()),
                isThinking = isThinking
            )
        }

        val header = textHeader.find(text)
        if (header != null) {
            val contentStart = header.range.last + 1
            val finalStart = finalHeader.find(text, contentStart)
            val blankBoundary = Regex("\\r?\\n[ \t]*\\r?\\n+").find(text, contentStart)
            val starBoundary = text.indexOf('*', contentStart).takeIf { it >= 0 }
            val boundaries = listOfNotNull(
                finalStart?.range?.first?.let { it to "final" },
                blankBoundary?.range?.first?.let { it to "blank" },
                starBoundary?.let { it to "star" }
            )
            val boundary = boundaries.minByOrNull { it.first }
            if (boundary == null) {
                return ParsedAssistantText(
                    thinking = text.substring(contentStart).trim(),
                    answer = "",
                    isThinking = true
                )
            }
            val end = boundary.first
            var thought = text.substring(contentStart, end).trim().trimEnd(')', ']', '}', '*').trimEnd()
            val answer = when (boundary.second) {
                "final" -> normalizeAnswerSpacing(text.substring(finalStart!!.range.last + 1))
                "blank" -> normalizeAnswerSpacing(text.substring(blankBoundary!!.range.last + 1))
                else -> normalizeAnswerSpacing(text.substring(end + 1))
            }
            // Remove any separator punctuation left by providers that concatenate `)*Answer`.
            thought = thought.trimEnd(')', ']', '}', '*').trimEnd()
            return ParsedAssistantText(thought, answer, false)
        }

        val leadingTrimmed = text.trimStart()
        if (isPartialHeader(leadingTrimmed)) {
            // Keep any unrelated preceding whitespace, but do not show a partial label.
            return ParsedAssistantText(answer = "", isThinking = true)
        }
        val partialTagStart = partialOpenTagStart(text)
        if (partialTagStart != null) {
            return ParsedAssistantText(answer = normalizeAnswerSpacing(text.substring(0, partialTagStart)), isThinking = true)
        }
        return ParsedAssistantText(answer = normalizeAnswerSpacing(text))
    }

    private fun isPartialHeader(prefix: String): Boolean {
        if (prefix.isEmpty()) return false
        return textHeaders.any { header ->
            header.startsWith(prefix, ignoreCase = true) ||
                (prefix.startsWith(header.substringBefore(':'), ignoreCase = true) &&
                    prefix.substringAfter(header.substringBefore(':'), "").all(Char::isWhitespace))
        }
    }

    private fun appendAnswerSegment(answer: StringBuilder, segment: String) {
        if (segment.isEmpty()) return
        if (answer.isNotEmpty() && !answer.last().isWhitespace() && !segment.first().isWhitespace()) {
            val left = answer.last()
            val right = segment.first()
            if ((left.isLetterOrDigit() && right.isLetterOrDigit()) ||
                (left in ".!?؟" && right.isLetterOrDigit())
            ) {
                answer.append(' ')
            }
        }
        answer.append(segment)
    }

    private fun partialOpenTagStart(value: String): Int? {
        val tagStart = value.lastIndexOf('<')
        if (tagStart < 0) return null
        val suffix = value.substring(tagStart)
        val isTagPrefix = xmlOpenPrefix.startsWith(suffix, ignoreCase = true) ||
            suffix.matches(Regex("(?i)<think\\s*"))
        return tagStart.takeIf { isTagPrefix }
    }

    /** Keeps a Markdown table header at the start of its own line, including after </think>. */
    private fun normalizeAnswerSpacing(value: String): String {
        val cleaned = value.replace("\r\n", "\n").replace('\r', '\n').trim()
        val tableHeaderAfterText = Regex("""(?m)^([^|\n]*\S)[ \t]*(?=\|[^\n]*\n[ \t]*\|?[ \t]*:?-{3,})""")
        return tableHeaderAfterText.replace(cleaned) { match -> match.groupValues[1] + "\n" }
    }
}
