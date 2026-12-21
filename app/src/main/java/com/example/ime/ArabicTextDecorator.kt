package com.example.ime

import java.text.Normalizer
import org.json.JSONArray

/** Applies the chosen archived Arabic decoration style to composing text. */
object ArabicTextDecorator {
    private const val SOURCE_SAMPLE = "زخرفة الكتابة"
    private const val ARABIZI_STYLE_INDEX = 11

    // The first map defines the source-letter order for every supplied style.
    private val DECORATION_BASE_ORDER = listOf(
        "ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط", "ئ", "ؤ", "ظ", "ذ", "د", "ز", "ر", "و", "ة"
    )

    internal fun loadStyleMaps(assetJson: String): Map<Int, Map<String, String>> {
        val styles = JSONArray(assetJson)
        val result = mutableMapOf<Int, Map<String, String>>()
        for (index in 0 until styles.length()) {
            val style = styles.getJSONObject(index)
            val id = style.getString("decoration_id").toInt()
            val replacements = style.getString("decoration_characters").split('-')
            require(id in 0..41 && id !in result && replacements.size == DECORATION_BASE_ORDER.size && replacements.none { it.isBlank() })
            if (id == 0) require(replacements == DECORATION_BASE_ORDER)
            result[id] = DECORATION_BASE_ORDER.zip(replacements).associate { (src, dst) -> normalizedKey(src) to attachLeadingMarks(dst) }
        }
        require(result.keys == (0..41).toSet()) { "Incomplete Arabic decoration maps" }
        return result
    }

    internal fun loadStyle41Map(assetJson: String): Map<String, String> {
        return loadStyleMaps(assetJson).getValue(41)
    }

    private fun attachLeadingMarks(value: String): String {
        var prefixEnd = 0
        while (prefixEnd < value.length && isCombiningMark(value.codePointAt(prefixEnd)))
            prefixEnd += Character.charCount(value.codePointAt(prefixEnd))
        if (prefixEnd == 0 || prefixEnd == value.length) return value
        val baseEnd = prefixEnd + Character.charCount(value.codePointAt(prefixEnd))
        return value.substring(prefixEnd, baseEnd) + value.substring(0, prefixEnd) + value.substring(baseEnd)
    }

    private data class LetterToken(
        val raw: String,
        val start: Int,
        val end: Int,
        val normalized: String,
        val marks: String
    )

    private data class Rule(
        val replacements: Map<String, String>,
        // Separator that follows each source letter in the reference style.
        // A single global separator would add kashidas where the reference has none.
        val separators: Map<String, String>,
        val fallbackMarks: String
    )

    private val ruleCache = mutableMapOf<String, Rule>()

    fun transform(
        text: String,
        styleIndex: Int,
        styleExamples: List<String>,
        enabled: Boolean = true,
        style41Map: Map<String, String> = emptyMap(),
        styleMaps: Map<Int, Map<String, String>> = emptyMap()
    ): String {
        if (!enabled || text.isEmpty() || styleIndex <= 0) return text
        styleMaps[styleIndex]?.let {
            return applyFullMap(text, it, stripArabicMarks = styleIndex == 41 || styleIndex == ARABIZI_STYLE_INDEX,
                arabiziFallback = styleIndex == ARABIZI_STYLE_INDEX)
        }
        if (styleIndex == ARABIZI_STYLE_INDEX) return arabizi(text)
        if (styleIndex == 41) return if (style41Map.isNotEmpty()) applyFullMap(text, style41Map, stripArabicMarks = true) else text
        if (styleIndex >= styleExamples.size) return text

        val sample = styleExamples[styleIndex]
        val cacheKey = "$styleIndex\u0000$sample"
        val rule = synchronized(ruleCache) {
            ruleCache.getOrPut(cacheKey) { buildRule(sample) }
        }
        return applyRule(text, rule)
    }

    private fun buildRule(label: String): Rule {
        val sample = label.replaceFirst(Regex("^\\s*\\d+\\s*[-–]\\s*"), "").trim()
        val sourceTokens = letterTokens(SOURCE_SAMPLE)
        val sampleTokens = letterTokens(sample)
        if (sampleTokens.isEmpty()) return Rule(emptyMap(), emptyMap(), "")

        val replacements = linkedMapOf<String, String>()
        // The gap belongs to the letter that precedes it in the reference style,
        // never to every letter in the user's text. This keeps "زِّخـ♥ـرفـ♥ـةّ"
        // instead of adding a kashida after ز and ر as well.
        val gapsBySource = linkedMapOf<String, LinkedHashMap<String, Int>>()
        align(sourceTokens, sampleTokens).forEach { (sourceIndex, sampleIndex) ->
            val key = sourceTokens[sourceIndex].normalized
            replacements.putIfAbsent(key, sampleTokens[sampleIndex].raw)
            val gap = if (sampleIndex + 1 < sampleTokens.size)
                sample.substring(sampleTokens[sampleIndex].end, sampleTokens[sampleIndex + 1].start)
            else ""
            // Word spaces are taken from the user's own text, not injected here.
            if (gap.none(Char::isWhitespace)) {
                val counts = gapsBySource.getOrPut(key) { linkedMapOf() }
                counts[gap] = (counts[gap] ?: 0) + 1
            }
        }
        val separators = gapsBySource.mapValues { (_, counts) ->
            counts.maxWithOrNull(compareBy<Map.Entry<String, Int>> { it.value }.thenBy { it.key.length })?.key.orEmpty()
        }

        val markCounts = linkedMapOf<String, Int>()
        sampleTokens.map { it.marks }.filter(String::isNotEmpty).forEach { marks ->
            markCounts[marks] = (markCounts[marks] ?: 0) + 1
        }
        val fallbackMarks = markCounts.entries.maxByOrNull { it.value }?.key.orEmpty()
        return Rule(replacements, separators, fallbackMarks)
    }

    private fun applyRule(text: String, rule: Rule): String {
        val result = StringBuilder(text.length + 16)
        var index = 0
        var previousArabicLetter = false
        // Flush after any combining marks of the letter, so the connector never
        // lands between a letter and its tashkeel.
        var pendingSeparator = ""
        fun flushSeparator() {
            if (pendingSeparator.isNotEmpty()) {
                result.append(pendingSeparator)
                pendingSeparator = ""
            }
        }
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val width = Character.charCount(codePoint)
            when {
                isArabicLetter(codePoint) -> {
                    flushSeparator()
                    val raw = String(Character.toChars(codePoint))
                    val key = normalizedKey(raw)
                    result.append(rule.replacements[key] ?: (raw + rule.fallbackMarks))
                    pendingSeparator = rule.separators[key].orEmpty()
                    previousArabicLetter = true
                }
                isCombiningMark(codePoint) && previousArabicLetter -> {
                    result.appendCodePoint(codePoint)
                }
                else -> {
                    flushSeparator()
                    result.appendCodePoint(codePoint)
                    previousArabicLetter = false
                }
            }
            index += width
        }
        flushSeparator()
        return result.toString()
    }

    private fun applyFullMap(text: String, map: Map<String, String>, stripArabicMarks: Boolean, arabiziFallback: Boolean = false): String {
        val result = StringBuilder(text.length + 8)
        fun mapped(character: String): String = map[normalizedKey(character)] ?: if (arabiziFallback) arabizi(character) else character
        var index = 0
        var previousArabicLetter = false
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val width = Character.charCount(codePoint)
            when {
                isArabicLetter(codePoint) -> {
                    val raw = String(Character.toChars(codePoint))
                    val normalized = Normalizer.normalize(raw, Normalizer.Form.NFKC)
                    if (normalized.codePointCount(0, normalized.length) > 1) {
                        var offset = 0
                        while (offset < normalized.length) {
                            val part = normalized.codePointAt(offset)
                            val character = String(Character.toChars(part))
                            if (isArabicLetter(part)) result.append(mapped(character))
                            else if (!stripArabicMarks || !isCombiningMark(part)) result.append(character)
                            offset += Character.charCount(part)
                        }
                    } else {
                        result.append(mapped(raw))
                    }
                    previousArabicLetter = true
                }
                isCombiningMark(codePoint) -> if (!stripArabicMarks || !previousArabicLetter) {
                    result.appendCodePoint(codePoint)
                }
                else -> { result.appendCodePoint(codePoint); previousArabicLetter = false }
            }
            index += width
        }
        return result.toString()
    }

    private fun arabizi(text: String): String {
        val map = mapOf(
            "ا" to "a", "ب" to "b", "ت" to "t", "ث" to "th", "ج" to "j",
            "ح" to "7", "خ" to "5", "د" to "d", "ذ" to "dh", "ر" to "r",
            "ز" to "z", "س" to "s", "ش" to "sh", "ص" to "9", "ض" to "9'",
            "ط" to "6", "ظ" to "6'", "ع" to "3", "غ" to "3'", "ف" to "f",
            "ق" to "8", "ك" to "k", "ل" to "l", "م" to "m", "ن" to "n",
            "ه" to "h", "و" to "w", "ي" to "y", "ة" to "h", "ء" to "2"
        )
        val result = StringBuilder(text.length + 8)
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val width = Character.charCount(codePoint)
            if (isArabicLetter(codePoint)) {
                val raw = String(Character.toChars(codePoint))
                result.append(map[normalizedKey(raw)] ?: raw)
            } else if (!isCombiningMark(codePoint)) {
                result.appendCodePoint(codePoint)
            }
            index += width
        }
        return result.toString()
    }

    private fun letterTokens(text: String): List<LetterToken> {
        val result = mutableListOf<LetterToken>()
        var tokenStart = -1
        val raw = StringBuilder()

        fun flush(end: Int) {
            if (tokenStart < 0) return
            val token = raw.toString()
            result += LetterToken(
                raw = token,
                start = tokenStart,
                end = end,
                normalized = normalizedKey(token),
                marks = combiningMarks(token)
            )
            raw.clear()
            tokenStart = -1
        }

        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val width = Character.charCount(codePoint)
            when {
                codePoint == 0x0640 -> flush(index) // tatweel is a separator, not a mapped letter
                isCombiningMark(codePoint) -> if (tokenStart >= 0) raw.appendCodePoint(codePoint)
                Character.isLetter(codePoint) -> {
                    flush(index)
                    tokenStart = index
                    raw.appendCodePoint(codePoint)
                }
                else -> flush(index)
            }
            index += width
        }
        flush(text.length)
        return result
    }

    private fun align(
        source: List<LetterToken>,
        target: List<LetterToken>
    ): List<Pair<Int, Int>> {
        if (source.isEmpty() || target.isEmpty()) return emptyList()
        val rows = source.size
        val columns = target.size
        val costs = Array(rows + 1) { DoubleArray(columns + 1) }
        val steps = Array(rows + 1) { IntArray(columns + 1) }
        for (i in 1..rows) {
            costs[i][0] = i.toDouble()
            steps[i][0] = 2 // skip source token
        }
        for (j in 1..columns) {
            costs[0][j] = j.toDouble()
            steps[0][j] = 3 // skip target token
        }
        for (i in 1..rows) {
            for (j in 1..columns) {
                val substitutionCost = if (source[i - 1].normalized == target[j - 1].normalized) 0.0 else 0.35
                val diagonal = costs[i - 1][j - 1] + substitutionCost
                val skipSource = costs[i - 1][j] + 1.0
                val skipTarget = costs[i][j - 1] + 1.0
                val best = minOf(diagonal, skipSource, skipTarget)
                costs[i][j] = best
                steps[i][j] = when (best) {
                    diagonal -> 1
                    skipSource -> 2
                    else -> 3
                }
            }
        }
        val pairs = mutableListOf<Pair<Int, Int>>()
        var i = rows
        var j = columns
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && steps[i][j] == 1 -> {
                    pairs += (i - 1) to (j - 1)
                    i--
                    j--
                }
                i > 0 && (j == 0 || steps[i][j] == 2) -> i--
                j > 0 -> j--
            }
        }
        return pairs.asReversed()
    }

    private fun normalizedKey(text: String): String {
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFKC)
        var index = 0
        while (index < normalized.length) {
            val codePoint = normalized.codePointAt(index)
            if (Character.isLetter(codePoint) && codePoint != 0x0640) {
                return String(Character.toChars(canonicalArabicLetter(codePoint)))
            }
            index += Character.charCount(codePoint)
        }
        return text
    }

    private fun canonicalArabicLetter(codePoint: Int): Int = when (codePoint) {
        0x0622, 0x0623, 0x0625, 0x0671 -> 0x0627 // alef variants
        0x0649, 0x06CC, 0x06CE, 0x06D0, 0x06D1, 0x06D2, 0x06D3 -> 0x064A
        0x06A9, 0x06AA, 0x06AB, 0x06AC, 0x06AD, 0x06AF, 0x06B0, 0x06B1, 0x06B3, 0x06B4 -> 0x0643
        0x067E, 0x067B, 0x067F, 0x0680, 0x066E -> 0x0628
        0x0686, 0x0687 -> 0x062C
        0x0698, 0x0692, 0x0693 -> 0x0632
        0x06C0 -> 0x0629
        0x06C1 -> 0x0647
        0x06C5, 0x06C6, 0x06C7, 0x06C8, 0x06C9, 0x06CB -> 0x0648
        else -> codePoint
    }

    private fun combiningMarks(text: String): String {
        val result = StringBuilder()
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            if (isCombiningMark(codePoint)) result.appendCodePoint(codePoint)
            index += Character.charCount(codePoint)
        }
        return result.toString()
    }

    private fun isArabicLetter(codePoint: Int): Boolean =
        codePoint != 0x0640 && Character.isLetter(codePoint) &&
            Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.ARABIC

    private fun isCombiningMark(codePoint: Int): Boolean {
        val type = Character.getType(codePoint)
        return type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt()
    }
}
