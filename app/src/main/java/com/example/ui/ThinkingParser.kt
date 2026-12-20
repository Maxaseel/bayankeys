package com.example.ui

/** Parsed assistant content; [isThinking] remains true while an open reasoning block streams. */
data class ParsedAssistantText(
    val thinking: String = "",
    val answer: String = "",
    val isThinking: Boolean = false
)

/**
 * Separates explicit reasoning from the user-facing answer. It is safe to call for every
 * streaming prefix: incomplete tags and internal headers are withheld instead of leaking.
 */
object ThinkingParser {
    private val textHeader = Regex("(?im)^[ \\t]*(Thinking Process|Thought|Reasoning)\\s*:")
    private val finalHeader = Regex("(?im)^[ \\t]*(?:Final(?: Answer)?|Answer|Response)\\s*:")
    private val xmlOpen = Regex("(?i)<(?:think|thinking|reasoning)\\s*>")
    private val xmlClose = Regex("(?i)</(?:think|thinking|reasoning)\\s*>")
    private val xmlOpenPrefixes = listOf("<think", "<thinking", "<reasoning")
    private val textHeaders = listOf("Thinking Process:", "Thought:", "Reasoning:")

    fun parse(text: String): ParsedAssistantText {
        val firstOpenTag = xmlOpen.find(text)
        if (firstOpenTag != null) {
            val answer = StringBuilder()
            val thoughts = mutableListOf<String>()
            var searchFrom = 0
            var answerEnd = 0
            var isThinking = false

            // A response can contain several reasoning blocks. Remove every one rather than
            // stopping after the first block and leaking later <think> tags into the answer.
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
                answer = removeRepeatedThinking(answer.toString(), thoughts),
                isThinking = isThinking
            )
        }

        val header = textHeader.find(text)
        if (header != null) {
            val contentStart = header.range.last + 1
            val finalStart = finalHeader.find(text, contentStart)
            val blankBoundary = Regex("\\r?\\n[ \\t]*\\r?\\n+").find(text, contentStart)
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
            thought = thought.trimEnd(')', ']', '}', '*').trimEnd()
            return ParsedAssistantText(thought, answer, false)
        }

        val leadingTrimmed = text.trimStart()
        if (isPartialHeader(leadingTrimmed)) {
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
            if ((left.isLetterOrDigit() && right.isLetterOrDigit()) || (left in ".!?؟" && right.isLetterOrDigit())) {
                answer.append(' ')
            }
        }
        answer.append(segment)
    }

    private fun partialOpenTagStart(value: String): Int? {
        val tagStart = value.lastIndexOf('<')
        if (tagStart < 0) return null
        val suffix = value.substring(tagStart)
        val isTagPrefix = xmlOpenPrefixes.any { it.startsWith(suffix, ignoreCase = true) } ||
            suffix.matches(Regex("(?i)<(?:think|thinking|reasoning)\\s*"))
        return tagStart.takeIf { isTagPrefix }
    }

    /**
     * Some providers put the same internal chain of thought in both reasoning_content and
     * content. Remove it only when a long beginning and ending of a thought are both present
     * in the visible answer; ordinary short answers are left untouched.
     */
    private fun removeRepeatedThinking(value: String, thoughts: List<String>): String {
        var result = value
        thoughts.filter { it.isNotBlank() }.forEach { thought ->
            val compactThought = compactWithIndices(thought).text
            if (compactThought.length < 48) return@forEach
            val compactAnswer = compactWithIndices(result)
            val startProbe = compactThought.take(32)
            val endProbe = compactThought.takeLast(32)
            val start = compactAnswer.text.indexOf(startProbe)
            val end = compactAnswer.text.indexOf(endProbe, start + startProbe.length)
            if (start < 0 || end < 0) return@forEach

            var originalStart = compactAnswer.originalIndices[start]
            val originalEnd = compactAnswer.originalIndices[end + endProbe.length - 1] + 1
            val prefix = result.substring(0, originalStart)
            if (prefix.length < 120 && prefix.none { it in '\u0600'..'\u06FF' }) originalStart = 0
            result = result.removeRange(originalStart, originalEnd)
        }
        return normalizeAnswerSpacing(result)
    }

    private data class CompactText(val text: String, val originalIndices: IntArray)

    private fun compactWithIndices(value: String): CompactText {
        val compact = StringBuilder(value.length)
        val indices = ArrayList<Int>(value.length)
        value.forEachIndexed { index, character ->
            if (!character.isWhitespace()) {
                compact.append(character)
                indices += index
            }
        }
        return CompactText(compact.toString(), indices.toIntArray())
    }

    /** Keeps a Markdown table header at the start of its own line, including after </think>. */
    private fun normalizeAnswerSpacing(value: String): String {
        val cleaned = value.replace("\r\n", "\n").replace('\r', '\n').trim()
        val tableHeaderAfterText = Regex("""(?m)^([^|\n]*\S)[ \t]*(?=\|[^\n]*\n[ \t]*\|?[ \t]*:?-{3,})""")
        return tableHeaderAfterText.replace(cleaned) { match -> match.groupValues[1] + "\n" }
    }
}
