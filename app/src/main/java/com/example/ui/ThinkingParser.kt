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
    private val textHeader = Regex("""(?im)^[ \t]*(?:\*{1,2}|#{1,6}[ \t]+)?(?:Thinking Process|Thinking|Thought|Reasoning|التفكير|التحليل)\*{0,2}[ \t]*:\*{0,2}""")
    private val finalHeader = Regex("""(?im)^[ \t]*(?:\*{1,2}|#{1,6}[ \t]+)?(?:Final(?: Answer| Response)?|Answer|Response|الإجابة النهائية|الرد النهائي)\*{0,2}[ \t]*:\*{0,2}""")
    private val unlabelledDraftStarts = listOf("The user wants me to", "The user is asking me to", "The user asked me to")
    private val draftPlanningCue = Regex("""(?im)^[ \t]*(?:Let me\b|I (?:should|need to)\b|Key corrections needed:)""")
    private val arabicParagraphStart = Regex("""\r?\n[ \t]*\r?\n[ \t]*(?=[\u0621-\u065F]+[ \t]+[\u0621-\u065F]+)""")
    private val blankBoundary = Regex("""\r?\n[ \t]*\r?\n+""")
    private val legacyStarBoundary = Regex("""[)\]}][ \t]*\*""")
    private val xmlOpen = Regex("(?i)<(?:think|thinking|reasoning)\\s*>")
    private val xmlClose = Regex("(?i)</(?:think|thinking|reasoning)\\s*>")
    private val xmlOpenPrefixes = listOf("<think", "<thinking", "<reasoning")
    private val textHeaders = listOf("Thinking Process:", "Thinking:", "Thought:", "Reasoning:", "التفكير:", "التحليل:")

    fun parse(
        text: String,
        providerReasoning: String = "",
        streaming: Boolean = false,
        preserveAnswerEdges: Boolean = false
    ): ParsedAssistantText {
        val inline = parseInline(text, streaming, preserveAnswerEdges)
        val thoughts = listOf(providerReasoning.trim(), inline.thinking).filter { it.isNotBlank() }.distinct()
        return inline.copy(
            thinking = thoughts.joinToString("\n\n"),
            answer = removeRepeatedThinking(inline.answer, thoughts, streaming, preserveAnswerEdges)
        )
    }

    private fun parseInline(text: String, streaming: Boolean, preserveAnswerEdges: Boolean): ParsedAssistantText {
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
            val outsideTags = parsePlainText(answer.toString(), streaming, preserveAnswerEdges)
            return ParsedAssistantText(
                thinking = (thoughts + outsideTags.thinking).filter { it.isNotBlank() }.joinToString("\n\n"),
                answer = outsideTags.answer,
                isThinking = isThinking || outsideTags.isThinking
            )
        }
        return parsePlainText(text, streaming, preserveAnswerEdges)
    }

    private fun parsePlainText(text: String, streaming: Boolean, preserveAnswerEdges: Boolean): ParsedAssistantText {
        val leading = text.trimStart()
        val header = textHeader.matchAt(leading, 0)
        if (header != null) {
            val start = header.range.last + 1
            // Explicit final markers outrank paragraph breaks inside the provider's thought.
            val end = finalHeader.find(leading, start)
                ?: legacyStarBoundary.find(leading, start)
                ?: if (!streaming) blankBoundary.find(leading, start) else null
            return splitAt(leading, start, end, preserveAnswerEdges)
        }

        // Some providers put a narrated English editing plan before an Arabic deliverable.
        // Require the specific opening and a separate planning cue before using the language switch.
        if (unlabelledDraftStarts.any { leading.startsWith(it, ignoreCase = true) }) {
            val cue = draftPlanningCue.find(leading)
            val final = finalHeader.find(leading)
            if (final != null || cue != null) {
                val end = final ?: arabicParagraphStart.find(leading, cue!!.range.last + 1)
                return splitAt(leading, 0, end, preserveAnswerEdges)
            }
            if (streaming) return ParsedAssistantText(thinking = leading, isThinking = true)
        }
        if (isPartialHeader(leading) || (streaming && leading.isNotEmpty() &&
                unlabelledDraftStarts.any { it.startsWith(leading, ignoreCase = true) })) {
            return ParsedAssistantText(isThinking = true)
        }
        val partialTagStart = partialOpenTagStart(text)
        if (partialTagStart != null) {
            return ParsedAssistantText(answer = normalizeAnswerSpacing(text.substring(0, partialTagStart), preserveAnswerEdges), isThinking = true)
        }
        return ParsedAssistantText(answer = normalizeAnswerSpacing(text, preserveAnswerEdges))
    }

    private fun splitAt(
        text: String,
        start: Int,
        separator: MatchResult?,
        preserveAnswerEdges: Boolean
    ): ParsedAssistantText {
        if (separator == null) return ParsedAssistantText(thinking = text.substring(start).trim(), isThinking = true)
        return ParsedAssistantText(
            thinking = text.substring(start, separator.range.first).trim().trimEnd(')', ']', '}', '*').trimEnd(),
            answer = normalizeAnswerSpacing(text.substring(separator.range.last + 1), preserveAnswerEdges)
        )
    }

    private fun isPartialHeader(prefix: String): Boolean {
        if (prefix.isEmpty()) return false
        return textHeaders.any { header ->
            val name = header.substringBefore(':')
            header.startsWith(prefix, ignoreCase = true) ||
                (prefix.startsWith(name, ignoreCase = true) && prefix.drop(name.length).all(Char::isWhitespace))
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

    /** Remove an exact long reasoning copy, never an unrelated span between two matches. */
    private fun removeRepeatedThinking(
        value: String,
        thoughts: List<String>,
        streaming: Boolean,
        preserveAnswerEdges: Boolean
    ): String {
        if (value.isEmpty() || thoughts.isEmpty()) return value
        var result = value
        for (thought in thoughts) {
            val compactThought = thought.filterNot(Char::isWhitespace)
            if (compactThought.length < 48) continue
            val compactAnswer = compactWithIndices(result)
            if (streaming && compactThought.startsWith(compactAnswer.text)) return ""
            if (compactAnswer.text.startsWith(compactThought)) {
                result = result.substring(compactAnswer.originalIndices[compactThought.lastIndex] + 1)
            }
        }
        return normalizeAnswerSpacing(result, preserveAnswerEdges)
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
    private fun normalizeAnswerSpacing(value: String, preserveAnswerEdges: Boolean): String {
        if (preserveAnswerEdges) return value
        val cleaned = value.replace("\r\n", "\n").replace('\r', '\n').trim()
        val tableHeaderAfterText = Regex("""(?m)^([^|\n]*\S)[ \t]*(?=\|[^\n]*\n[ \t]*\|?[ \t]*:?-{3,})""")
        return tableHeaderAfterText.replace(cleaned) { match -> match.groupValues[1] + "\n" }
    }
}
