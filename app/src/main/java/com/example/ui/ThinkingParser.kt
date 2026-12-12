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
    private val arabicFinalHeader = Regex("(?im)^[ \\t]*(?:الإجابة(?:\\s+النهائية)?|الرد\\s+النهائي)\\s*[:：]\\s*")
    // Distinctive internal drafting/self-talk markers; ordinary explanatory Arabic is untouched.
    private val arabicInternalStart = Regex(
        "(?im)^[ \\t]*(?:المستخدم\\s+يسأل|لدي\\s+نتائج\\s+بحث|يجب\\s+أن\\s+أستخدمها|من\\s+النتائج\\s*:|أفضل\\s+رقم|الصياغة\\s*:|هل\\s+يجب\\s+أن\\s+أذكر|سأكتب\\s+الإجابة|تأكد\\s+من\\s+تضمين|يجب\\s+أن\\s+أكون\\s+واضح|ملاحظات\\s+داخلية|التحليل\\s+الداخلي)"
    )
    private val xmlOpen = Regex("(?i)<think\\s*>")
    private val xmlClose = Regex("(?i)</think\\s*>")
    private val xmlOpenPrefix = "<think"
    private val textHeaders = listOf("Thinking Process:", "Thought:", "Reasoning:")
    private val arabicInternalMarkers = listOf(
        "المستخدم يسأل", "لدي نتائج بحث", "يجب أن أستخدمها", "من النتائج", "أفضل رقم",
        "الصياغة", "هل يجب أن أذكر", "سأكتب الإجابة", "تأكد من تضمين",
        "يجب أن أكون واضح", "ملاحظات داخلية", "التحليل الداخلي"
    )
    private val arabicFinalMarkers = listOf("الإجابة النهائية", "الإجابة", "الرد النهائي")

    fun parse(text: String): ParsedAssistantText {
        // Providers may mix a long Arabic draft with one or more <think> blocks. Handle the
        // outer draft first; otherwise the XML branch would expose everything before <think>.
        val internalStartIndex = arabicInternalStart.find(text)?.range?.first
            ?: findFlexibleMarker(text, arabicInternalMarkers)?.start
        if (internalStartIndex != null) {
            val finalHeaders = arabicFinalHeader.findAll(text, internalStartIndex).map { it.range }.toMutableList()
            findFlexibleMarkers(text, arabicFinalMarkers, internalStartIndex).forEach { range ->
                if (finalHeaders.none { it.first == range.first }) finalHeaders += range
            }
            if (finalHeaders.isEmpty()) {
                return ParsedAssistantText(
                    thinking = text.substring(internalStartIndex).trim(),
                    answer = normalizeAnswerSpacing(text.substring(0, internalStartIndex)),
                    isThinking = true
                )
            }
            // Draft answers may precede the actual final answer; keep only the last labeled answer.
            val final = finalHeaders.maxBy { it.first }
            val rawAnswer = unwrapSingleQuote(text.substring(final.last + 1))
            return ParsedAssistantText(
                thinking = text.substring(internalStartIndex, final.first).trim(),
                answer = normalizeAnswerSpacing(selectLastRepeatedAnswer(rawAnswer)),
                isThinking = false
            )
        }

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
                if (partialTagStart == null) appendAnswerSegment(answer, trailing)
                else {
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
            val blankBoundary = Regex("\\r?\\n[ \\t]*\\r?\\n+").find(text, contentStart)
            val starBoundary = text.indexOf('*', contentStart).takeIf { it >= 0 }
            val boundary = listOfNotNull(
                finalStart?.range?.first?.let { it to "final" },
                blankBoundary?.range?.first?.let { it to "blank" },
                starBoundary?.let { it to "star" }
            ).minByOrNull { it.first }
            if (boundary == null) {
                return ParsedAssistantText(thinking = text.substring(contentStart).trim(), isThinking = true)
            }
            val end = boundary.first
            val thought = text.substring(contentStart, end).trim().trimEnd(')', ']', '}', '*').trimEnd()
            val answer = when (boundary.second) {
                "final" -> normalizeAnswerSpacing(text.substring(finalStart!!.range.last + 1))
                "blank" -> normalizeAnswerSpacing(text.substring(blankBoundary!!.range.last + 1))
                else -> normalizeAnswerSpacing(text.substring(end + 1))
            }
            return ParsedAssistantText(thought, answer, false)
        }

        val leadingTrimmed = text.trimStart()
        if (isPartialHeader(leadingTrimmed)) return ParsedAssistantText(answer = "", isThinking = true)
        val partialTagStart = partialOpenTagStart(text)
        if (partialTagStart != null) {
            return ParsedAssistantText(answer = normalizeAnswerSpacing(text.substring(0, partialTagStart)), isThinking = true)
        }
        val partialInternalStart = partialArabicInternalStart(text)
        if (partialInternalStart != null) {
            return ParsedAssistantText(
                answer = normalizeAnswerSpacing(text.substring(0, partialInternalStart)),
                isThinking = true
            )
        }
        // Do not reveal a partial Arabic final-answer label while it is still arriving.
        val partialArabicFinal = partialArabicFinalStart(text)
        if (partialArabicFinal != null) {
            return ParsedAssistantText(answer = normalizeAnswerSpacing(text.substring(0, partialArabicFinal)), isThinking = true)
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
            if ((left.isLetterOrDigit() && right.isLetterOrDigit()) || (left in ".!?؟" && right.isLetterOrDigit())) answer.append(' ')
        }
        answer.append(segment)
    }

    private fun unwrapSingleQuote(value: String): String {
        val trimmed = value.trim()
        if (trimmed.length < 2) return trimmed
        val pairs = listOf('"' to '"', '\'' to '\'', '“' to '”', '«' to '»')
        val firstLine = trimmed.substringBefore('\n')
        val rest = trimmed.substringAfter('\n', "")
        val unwrappedLine = pairs.firstNotNullOfOrNull { (open, close) ->
            firstLine.takeIf { it.length >= 2 && it.first() == open && it.last() == close }
                ?.drop(1)?.dropLast(1)
        }
        return when {
            unwrappedLine != null && rest.isNotEmpty() -> "$unwrappedLine\n$rest"
            unwrappedLine != null -> unwrappedLine.trim()
            pairs.any { (open, close) -> trimmed.first() == open && trimmed.last() == close } -> trimmed.drop(1).dropLast(1).trim()
            else -> trimmed
        }
    }

    private fun partialOpenTagStart(value: String): Int? {
        val tagStart = value.lastIndexOf('<')
        if (tagStart < 0) return null
        val suffix = value.substring(tagStart)
        val isTagPrefix = xmlOpenPrefix.startsWith(suffix, ignoreCase = true) || suffix.matches(Regex("(?i)<think\\s*"))
        return tagStart.takeIf { isTagPrefix }
    }

    private fun partialArabicFinalStart(value: String): Int? {
        val lineStart = value.lastIndexOf('\n') + 1
        val suffix = value.substring(lineStart).trimStart()
        val labels = listOf("الإجابة النهائية", "الإجابة", "الرد النهائي")
        return lineStart.takeIf { candidate ->
            val labelPrefix = labels.any { it.startsWith(suffix, ignoreCase = true) }
            labelPrefix || labels.any { suffix.startsWith(it, ignoreCase = true) && suffix.removePrefix(it).all { c -> c.isWhitespace() || c == ':' || c == '：' } }
        }
    }

    private fun partialArabicInternalStart(value: String): Int? {
        val lineStart = value.lastIndexOf('\n') + 1
        val suffix = value.substring(lineStart).trimStart()
        val labels = listOf(
            "المستخدم يسأل", "لدي نتائج بحث", "يجب أن أستخدمها", "من النتائج:", "أفضل رقم",
            "الصياغة:", "هل يجب أن أذكر", "سأكتب الإجابة", "تأكد من تضمين",
            "يجب أن أكون واضح", "ملاحظات داخلية", "التحليل الداخلي"
        )
        val prefix = labels.any { it.startsWith(suffix, ignoreCase = true) }
        val completed = labels.any { label ->
            suffix.startsWith(label, ignoreCase = true) &&
                suffix.removePrefix(label).all { it.isWhitespace() || it == ':' || it == '：' }
        }
        return lineStart.takeIf { suffix.isNotEmpty() && (prefix || completed) }
    }

    private data class FlexibleMarker(val start: Int, val endExclusive: Int)

    private fun findFlexibleMarker(value: String, markers: List<String>, fromIndex: Int = 0): FlexibleMarker? =
        findFlexibleMarkers(value, markers, fromIndex)
            .minByOrNull { it.first }
            ?.let { FlexibleMarker(it.first, it.last + 1) }

    /** Matches labels even when a provider inserts spaces or line breaks between characters. */
    private fun findFlexibleMarkers(value: String, markers: List<String>, fromIndex: Int = 0): List<IntRange> {
        val compact = StringBuilder(value.length)
        val originalIndex = ArrayList<Int>(value.length)
        value.forEachIndexed { index, character ->
            if (!character.isWhitespace()) {
                compact.append(character)
                originalIndex += index
            }
        }
        val compactValue = compact.toString()
        return markers.flatMap { marker ->
            val target = marker.filterNot(Char::isWhitespace)
            buildList {
                var searchFrom = 0
                while (searchFrom < compactValue.length) {
                    val compactStart = compactValue.indexOf(target, searchFrom)
                    if (compactStart < 0) break
                    val start = originalIndex[compactStart]
                    if (start >= fromIndex) {
                        var end = originalIndex[compactStart + target.length - 1] + 1
                        while (end < value.length && (value[end].isWhitespace() || value[end] == ':' || value[end] == '：')) end++
                        add(start until end)
                    }
                    searchFrom = compactStart + 1
                }
            }
        }
    }

    /** Keeps a Markdown table header at the start of its own line, including after </think>. */
    private fun normalizeAnswerSpacing(value: String): String {
        val cleaned = value.replace("\r\n", "\n").replace('\r', '\n').trim()
            .lines()
            .joinToString("\n") { line ->
                if (line.trimStart().startsWith("http://", ignoreCase = true) ||
                    line.trimStart().startsWith("https://", ignoreCase = true)
                ) line.replace(Regex("\\s+"), "") else line
            }
        val tableHeaderAfterText = Regex("""(?m)^([^|\n]*\S)[ \t]*(?=\|[^\n]*\n[ \t]*\|?[ \t]*:?-{3,})""")
        return tableHeaderAfterText.replace(cleaned) { match -> match.groupValues[1] + "\n" }
    }

    /**
     * Some providers append a second polished answer after a streamed draft. The two copies can
     * differ only by whitespace inserted between Arabic characters, so compare a compact prefix
     * while returning the original text unchanged. This is deliberately conservative: it only
     * activates for a long repeated prefix and keeps the last copy.
     */
    private fun selectLastRepeatedAnswer(value: String): String {
        val trimmed = value.trim()
        if (trimmed.length < 120) return trimmed
        val prefixChars = trimmed.take(100).filter(Char::isLetterOrDigit).take(18)
        if (prefixChars.length < 12) return trimmed
        val pattern = prefixChars.asIterable().joinToString("\\s*") { Regex.escape(it.toString()) }
        val occurrences = Regex(pattern).findAll(trimmed).toList()
        val last = occurrences.lastOrNull() ?: return trimmed
        val first = occurrences.firstOrNull() ?: return trimmed
        return if (last.range.first > first.range.first + 64) trimmed.substring(last.range.first).trim() else trimmed
    }
}
