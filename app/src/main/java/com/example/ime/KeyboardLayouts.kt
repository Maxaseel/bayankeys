package com.example.ime

import android.content.Context
import com.example.data.model.KeyboardLanguage
import com.example.data.model.NumberRowStyle

enum class KeyboardLayer {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2,
    NUMPAD
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val shiftLabel: String = label.uppercase(),
    val shiftOutput: String = output.uppercase(),
    val longPressChars: List<String> = emptyList(),
    val weight: Float = 1f,
    val kind: KeyKind = KeyKind.CHARACTER
)

enum class KeyKind {
    CHARACTER,
    OPERATOR,
    SHIFT,
    BACKSPACE,
    SYMBOLS_TOGGLE,
    NUMBER_PAD_TOGGLE,
    LANGUAGE_SWITCH,
    SPACE,
    ENTER,
    EMOJI,
    EMOJI_COMMA
}

object KeyboardLayouts {

    private data class LanguageAssetData(
        val popupVariants: Map<String, List<String>> = emptyMap(),
        val labels: Map<String, String> = emptyMap()
    )

    private var assetsLoaded = false
    private var assetLetterRows: Map<KeyboardLanguage, List<List<KeySpec>>> = emptyMap()
    private var assetLanguageData: Map<KeyboardLanguage, LanguageAssetData> = emptyMap()

    /**
     * Loads the source keyboard data shipped with the supplied asset archive.
     * The built-in layouts remain available when an asset is missing or malformed.
     */
    @Synchronized
    fun initializeFromAssets(context: Context) {
        if (assetsLoaded) return
        val assetManager = context.applicationContext.assets
        val layoutFiles = mapOf(
            KeyboardLanguage.ARABIC to "arabic.txt",
            KeyboardLanguage.ENGLISH to "qwerty.txt",
            KeyboardLanguage.FRENCH to "qwerty.txt",
            KeyboardLanguage.SPANISH to "qwerty.txt",
            KeyboardLanguage.TURKISH to "turkish.txt"
        )
        val languageData = buildMap {
            layoutFiles.keys.forEach { language ->
                val data = runCatching {
                    assetManager.open("language_key_texts/${language.code}.txt")
                        .bufferedReader().use { parseLanguageAsset(it.readText()) }
                }.getOrDefault(LanguageAssetData())
                put(language, data)
            }
        }
        val loaded = buildMap {
            layoutFiles.forEach { (language, fileName) ->
                val rows = runCatching {
                    assetManager.open("layouts/$fileName").bufferedReader().useLines { lines ->
                        val parsedRows = mutableListOf<MutableList<KeySpec>>()
                        var current = mutableListOf<KeySpec>()
                        lines.forEach { rawLine ->
                            val line = rawLine.trim()
                            if (line.isEmpty()) {
                                if (current.isNotEmpty()) {
                                    parsedRows += current
                                    current = mutableListOf()
                                }
                            } else {
                                val value = line.first().toString()
                                current += KeySpec(
                                    label = value,
                                    output = value,
                                    shiftLabel = value.uppercase(),
                                    shiftOutput = value.uppercase(),
                                    longPressChars = languageData[language]?.popupVariants?.get(value).orEmpty()
                                )
                            }
                        }
                        if (current.isNotEmpty()) parsedRows += current
                        parsedRows.map { it.toList() }
                    }
                }.getOrNull()
                if (!rows.isNullOrEmpty() && rows.all { it.isNotEmpty() }) put(language, rows)
            }
        }
        assetLetterRows = loaded
        assetLanguageData = languageData
        assetsLoaded = true
    }

    private fun parseLanguageAsset(text: String): LanguageAssetData {
        val popup = linkedMapOf<String, List<String>>()
        val labels = linkedMapOf<String, String>()
        var section = ""
        text.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.removePrefix("[").removeSuffix("]")
                return@forEach
            }
            when (section) {
                "popup_keys" -> {
                    val tokens = line.split(Regex("\\s+")).filter { it.isNotEmpty() }
                    if (tokens.size > 1 && tokens.first() != "punctuation") {
                        popup[tokens.first()] = tokens.drop(1)
                            .filterNot { it.startsWith("!fixedColumnOrder!") }
                            .flatMap { it.split("|") }
                            .filter { it.isNotEmpty() }
                            .distinct()
                    }
                }
                "labels" -> {
                    val separator = line.indexOf(':')
                    if (separator > 0) labels[line.substring(0, separator).trim()] = line.substring(separator + 1).trim()
                }
            }
        }
        return LanguageAssetData(popupVariants = popup, labels = labels)
    }

    private val arabicLongPressVariants = listOf("َ", "ُ", "ِ", "ّ", "ْ", "ً", "ٌ", "ٍ", "ـ")
    private val latinLongPressVariants = mapOf(
        'a' to listOf("á", "à", "â", "ä", "ã", "å", "æ"),
        'c' to listOf("ç", "ć", "č"), 'e' to listOf("é", "è", "ê", "ë"),
        'i' to listOf("í", "ì", "î", "ï"), 'n' to listOf("ñ", "ń"),
        'o' to listOf("ó", "ò", "ô", "ö", "õ", "ø", "œ"),
        's' to listOf("ß", "ś", "š"), 'u' to listOf("ú", "ù", "û", "ü"),
        'y' to listOf("ý", "ÿ"), 'z' to listOf("ž"), 'g' to listOf("ğ")
    )

    private fun addDefaultLongPressVariants(
        rows: List<List<KeySpec>>,
        language: KeyboardLanguage,
        layer: KeyboardLayer
    ): List<List<KeySpec>> = rows.map { row ->
        row.map { key ->
            if (key.kind != KeyKind.CHARACTER || key.longPressChars.isNotEmpty()) return@map key
            val label = key.output.lowercase()
            val variants = when {
                language == KeyboardLanguage.ARABIC && label.any { it in '\u0621'..'\u064A' } -> arabicLongPressVariants
                label.length == 1 && label[0] in 'a'..'z' -> latinLongPressVariants[label[0]] ?: listOf("${label}́", "${label}̀")
                layer == KeyboardLayer.LETTERS -> listOf("${key.output}́", "${key.output}̀")
                else -> listOf("…", "•", "°")
            }
            key.copy(longPressChars = variants.filter { it != key.output }.distinct())
        }
    }

    val numberRow: List<KeySpec> = listOf(
        KeySpec("1", "1", "1", "1", listOf("١")),
        KeySpec("2", "2", "2", "2", listOf("٢")),
        KeySpec("3", "3", "3", "3", listOf("٣")),
        KeySpec("4", "4", "4", "4", listOf("٤")),
        KeySpec("5", "5", "5", "5", listOf("٥")),
        KeySpec("6", "6", "6", "6", listOf("٦")),
        KeySpec("7", "7", "7", "7", listOf("٧")),
        KeySpec("8", "8", "8", "8", listOf("٨")),
        KeySpec("9", "9", "9", "9", listOf("٩")),
        KeySpec("0", "0", "0", "0", listOf("٠"))
    )

    val numberRowArabic: List<KeySpec> = listOf(
        KeySpec("١", "١", "١", "١", listOf("1")),
        KeySpec("٢", "٢", "٢", "٢", listOf("2")),
        KeySpec("٣", "٣", "٣", "٣", listOf("3")),
        KeySpec("٤", "٤", "٤", "٤", listOf("4")),
        KeySpec("٥", "٥", "٥", "٥", listOf("5")),
        KeySpec("٦", "٦", "٦", "٦", listOf("6")),
        KeySpec("٧", "٧", "٧", "٧", listOf("7")),
        KeySpec("٨", "٨", "٨", "٨", listOf("8")),
        KeySpec("٩", "٩", "٩", "٩", listOf("9")),
        KeySpec("٠", "٠", "٠", "٠", listOf("0"))
    )

    private val arabicRowsNormal: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("ض", "ض", "َ", "َ"),
            KeySpec("ص", "ص", "ً", "ً"),
            KeySpec("ث", "ث", "ُ", "ُ"),
            KeySpec("ق", "ق", "ٌ", "ٌ", listOf("ڨ")),
            KeySpec("ف", "ف", "ِ", "ِ", listOf("ڤ", "ڢ", "ڥ")),
            KeySpec("غ", "غ", "ٍ", "ٍ"),
            KeySpec("ع", "ع", "ْ", "ْ"),
            KeySpec("ه", "ه", "ّ", "ّ", listOf("ﻫ", "ه‍")),
            KeySpec("خ", "خ", "أ", "أ"),
            KeySpec("ح", "ح", "إ", "إ"),
            KeySpec("ج", "ج", "آ", "آ", listOf("چ"))
        ),
        listOf(
            KeySpec("ش", "ش", "ـ", "ـ", listOf("ڜ")),
            KeySpec("س", "س", "«", "«"),
            KeySpec("ي", "ي", "»", "»", listOf("ئ", "ى")),
            KeySpec("ب", "ب", "(", "(", listOf("پ")),
            KeySpec("ل", "ل", ")", ")", listOf("ﻻ", "لا", "ﻷ", "لأ", "ﻹ", "لإ", "ﻵ", "لآ")),
            KeySpec("ا", "ا", "أ", "أ", listOf("آ", "ء", "أ", "إ", "ٱ")),
            KeySpec("ت", "ت", "إ", "إ", listOf("ة")),
            KeySpec("ن", "ن", "آ", "آ"),
            KeySpec("م", "م", "؛", "؛"),
            KeySpec("ك", "ك", ":", ":", listOf("گ", "ک")),
            KeySpec("ط", "ط", "ظ", "ظ")
        ),
        listOf(
            KeySpec("ذ", "ذ", "ذ", "ذ"),
            KeySpec("ء", "ء", "ء", "ء"),
            KeySpec("ؤ", "ؤ", "ؤ", "ؤ"),
            KeySpec("ر", "ر", "ر", "ر"),
            KeySpec("ى", "ى", "ى", "ى", listOf("ئ")),
            KeySpec("ة", "ة", "ة", "ة"),
            KeySpec("و", "و", "و", "و", listOf("ؤ")),
            KeySpec("ز", "ز", "ز", "ز", listOf("ژ")),
            KeySpec("ظ", "ظ", "ظ", "ظ"),
            KeySpec("د", "د", "د", "د"),
            KeySpec("⌫", "", "⌫", "", weight = 1.35f, kind = KeyKind.BACKSPACE)
        )
    )

    private val englishRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", "q", "Q", "Q", listOf("1")),
            KeySpec("w", "w", "W", "W", listOf("2")),
            KeySpec("e", "e", "E", "E", listOf("3", "é", "è")),
            KeySpec("r", "r", "R", "R", listOf("4")),
            KeySpec("t", "t", "T", "T", listOf("5")),
            KeySpec("y", "y", "Y", "Y", listOf("6")),
            KeySpec("u", "u", "U", "U", listOf("7", "ü", "ú")),
            KeySpec("i", "i", "I", "I", listOf("8", "í", "î")),
            KeySpec("o", "o", "O", "O", listOf("9", "ö", "ó")),
            KeySpec("p", "p", "P", "P", listOf("0"))
        ),
        listOf(
            KeySpec("a", "a", "A", "A", listOf("@", "á", "à")),
            KeySpec("s", "s", "S", "S", listOf("ş", "ß")),
            KeySpec("d", "d", "D", "D"),
            KeySpec("f", "f", "F", "F"),
            KeySpec("g", "g", "G", "G", listOf("ğ")),
            KeySpec("h", "h", "H", "H"),
            KeySpec("j", "j", "J", "J"),
            KeySpec("k", "k", "K", "K"),
            KeySpec("l", "l", "L", "L")
        ),
        listOf(
            KeySpec("⇧", "", "⇧", "", weight = 1.45f, kind = KeyKind.SHIFT),
            KeySpec("z", "z", "Z", "Z"),
            KeySpec("x", "x", "X", "X"),
            KeySpec("c", "c", "C", "C", listOf("ç")),
            KeySpec("v", "v", "V", "V"),
            KeySpec("b", "b", "B", "B"),
            KeySpec("n", "n", "N", "N", listOf("ñ")),
            KeySpec("m", "m", "M", "M"),
            KeySpec("⌫", "", "⌫", "", weight = 1.45f, kind = KeyKind.BACKSPACE)
        )
    )

    private val frenchRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("a", "a", "A", "A", listOf("à", "â")),
            KeySpec("z", "z", "Z", "Z"),
            KeySpec("e", "e", "E", "E", listOf("é", "è", "ê")),
            KeySpec("r", "r", "R", "R"),
            KeySpec("t", "t", "T", "T"),
            KeySpec("y", "y", "Y", "Y"),
            KeySpec("u", "u", "U", "U", listOf("ù", "û")),
            KeySpec("i", "i", "I", "I", listOf("î", "ï")),
            KeySpec("o", "o", "O", "O", listOf("ô")),
            KeySpec("p", "p", "P", "P")
        ),
        listOf(
            KeySpec("q", "q", "Q", "Q"),
            KeySpec("s", "s", "S", "S"),
            KeySpec("d", "d", "D", "D"),
            KeySpec("f", "f", "F", "F"),
            KeySpec("g", "g", "G", "G"),
            KeySpec("h", "h", "H", "H"),
            KeySpec("j", "j", "J", "J"),
            KeySpec("k", "k", "K", "K"),
            KeySpec("l", "l", "L", "L"),
            KeySpec("m", "m", "M", "M")
        ),
        listOf(
            KeySpec("⇧", "", "⇧", "", weight = 1.45f, kind = KeyKind.SHIFT),
            KeySpec("w", "w", "W", "W"),
            KeySpec("x", "x", "X", "X"),
            KeySpec("c", "c", "C", "C", listOf("ç")),
            KeySpec("v", "v", "V", "V"),
            KeySpec("b", "b", "B", "B"),
            KeySpec("n", "n", "N", "N"),
            KeySpec("'", "'", "'", "'"),
            KeySpec("⌫", "", "⌫", "", weight = 1.45f, kind = KeyKind.BACKSPACE)
        )
    )

    private val spanishRows: List<List<KeySpec>> = listOf(
        englishRows[0],
        englishRows[1] + listOf(KeySpec("ñ", "ñ", "Ñ", "Ñ")),
        englishRows[2]
    )

    private val turkishRows: List<List<KeySpec>> = listOf(
        englishRows[0] + listOf(KeySpec("ğ", "ğ", "Ğ", "Ğ"), KeySpec("ü", "ü", "Ü", "Ü")),
        englishRows[1] + listOf(KeySpec("ş", "ş", "Ş", "Ş"), KeySpec("i", "i", "İ", "İ")),
        listOf(
            KeySpec("⇧", "", "⇧", "", weight = 1.35f, kind = KeyKind.SHIFT),
            KeySpec("z", "z", "Z", "Z"),
            KeySpec("x", "x", "X", "X"),
            KeySpec("c", "c", "C", "C"),
            KeySpec("v", "v", "V", "V"),
            KeySpec("b", "b", "B", "B"),
            KeySpec("n", "n", "N", "N"),
            KeySpec("m", "m", "M", "M"),
            KeySpec("ö", "ö", "Ö", "Ö"),
            KeySpec("ç", "ç", "Ç", "Ç"),
            KeySpec("⌫", "", "⌫", "", weight = 1.35f, kind = KeyKind.BACKSPACE)
        )
    )

    val symbols1Rows: List<List<KeySpec>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { KeySpec(it) },
        listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/").map { KeySpec(it) },
        listOf(
            KeySpec("=\\<", "", "=\\<", "", weight = 1.4f, kind = KeyKind.SYMBOLS_TOGGLE),
            KeySpec("*"), KeySpec("\""), KeySpec("'"), KeySpec(":"), KeySpec(";"), KeySpec("!"), KeySpec("?"),
            KeySpec("⌫", "", "⌫", "", weight = 1.4f, kind = KeyKind.BACKSPACE)
        )
    )

    val symbols2Rows: List<List<KeySpec>> = listOf(
        listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆").map { KeySpec(it) },
        listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").map { KeySpec(it) },
        listOf(
            KeySpec("?123", "", "?123", "", weight = 1.4f, kind = KeyKind.SYMBOLS_TOGGLE),
            KeySpec("%"), KeySpec("©"), KeySpec("®"), KeySpec("™"), KeySpec("✓"), KeySpec("["), KeySpec("]"),
            KeySpec("⌫", "", "⌫", "", weight = 1.4f, kind = KeyKind.BACKSPACE)
        )
    )

    fun bottomRow(language: KeyboardLanguage, layer: KeyboardLayer, isSearchField: Boolean = false): List<KeySpec> {
        val languageData = assetLanguageData[language]
        val comma = languageData?.labels?.get("comma") ?: if (language == KeyboardLanguage.ARABIC) "،" else ","
        val question = languageData?.labels?.get("question") ?: if (language == KeyboardLanguage.ARABIC) "؟" else "?"
        val toggleLabel = if (layer == KeyboardLayer.LETTERS) {
            languageData?.labels?.get("symbol") ?: if (language == KeyboardLanguage.ARABIC) "٣٢١؟" else "?123"
        } else languageData?.labels?.get("alphabet") ?: if (language == KeyboardLanguage.ARABIC) "أ‌ب‌ج" else "ABC"
        val dotLongPress = if (language == KeyboardLanguage.ARABIC) {
            listOf("ٕ", "ٔ", "ْ", "ٍ", "ٌ", "ً", "ّ", "ٖ", "ٰ", "ٓ", "ِ", "ُ", "َ", "ـ")
        } else listOf(question, "!", "…")
        val navigationKey = if (layer == KeyboardLayer.LETTERS) {
            KeySpec("🌐", "", "🌐", "", weight = 0.9f, kind = KeyKind.LANGUAGE_SWITCH)
        } else {
            val numberLabel = if (language == KeyboardLanguage.ARABIC) "١٢\n٣٤" else "12\n34"
            KeySpec(numberLabel, "", numberLabel, "", weight = 0.9f, kind = KeyKind.NUMBER_PAD_TOGGLE)
        }
        return listOf(
            KeySpec(toggleLabel, "", toggleLabel, "", weight = 1.25f, kind = KeyKind.SYMBOLS_TOGGLE),
            KeySpec(comma, comma, comma, comma, listOf("؛", ":"), weight = 0.75f),
            navigationKey,
            KeySpec(language.spaceLabel, " ", language.spaceLabel, " ", weight = 3.5f, kind = KeyKind.SPACE),
            KeySpec(".", ".", ".", ".", dotLongPress, weight = 0.75f),
            KeySpec(
                if (isSearchField) "⌕" else "→",
                if (isSearchField) "" else "\n",
                if (isSearchField) "⌕" else "→",
                if (isSearchField) "" else "\n",
                weight = 1.55f,
                kind = KeyKind.ENTER
            )
        )
    }

    private fun ensureBackspaceKey(rows: List<List<KeySpec>>): List<List<KeySpec>> {
        if (rows.isEmpty() || rows.any { row -> row.any { it.kind == KeyKind.BACKSPACE } }) return rows
        val lastRow = rows.last()
        return rows.dropLast(1) + listOf(
            lastRow + KeySpec("⌫", "", "⌫", "", weight = 1.35f, kind = KeyKind.BACKSPACE)
        )
    }

    private fun ensureShiftKey(rows: List<List<KeySpec>>): List<List<KeySpec>> {
        if (rows.isEmpty() || rows.any { row -> row.any { it.kind == KeyKind.SHIFT } }) return rows
        val lastRow = rows.last().toMutableList()
        lastRow.add(0, KeySpec("⇧", "", "⇧", "", weight = 1.35f, kind = KeyKind.SHIFT))
        return rows.dropLast(1) + listOf(lastRow)
    }

    private fun numpadRows(language: KeyboardLanguage, numberRowStyle: NumberRowStyle): List<List<KeySpec>> {
        val arabic = numberRowStyle == NumberRowStyle.ARABIC_EASTERN
        fun d(western: String, eastern: String): KeySpec =
            if (arabic) KeySpec(eastern, eastern, eastern, eastern, listOf(western))
            else KeySpec(western, western, western, western, listOf(eastern))

        val lettersLabel = if (language == KeyboardLanguage.ARABIC) "أ‌ب‌ج" else "ABC"
        val symbolsLabel = if (language == KeyboardLanguage.ARABIC) "٣٢١؟" else "?123"
        val comma = if (language == KeyboardLanguage.ARABIC) "،" else ","
        val languageLabel = language.spaceLabel
        return listOf(
            listOf(
                KeySpec("+", "+", "+", "+", listOf("("), kind = KeyKind.OPERATOR),
                d("1", "١"), d("2", "٢"), d("3", "٣"),
                KeySpec("%", "%", "%", "%", listOf("\$"), kind = KeyKind.OPERATOR)
            ),
            listOf(
                KeySpec("−", "-", "−", "-", listOf(")"), kind = KeyKind.OPERATOR),
                d("4", "٤"), d("5", "٥"), d("6", "٦"),
                KeySpec(languageLabel, "", languageLabel, "", kind = KeyKind.LANGUAGE_SWITCH)
            ),
            listOf(
                KeySpec("*", "*", "*", "*", listOf("/"), kind = KeyKind.OPERATOR),
                d("7", "٧"), d("8", "٨"), d("9", "٩"),
                KeySpec("⌫", "", "⌫", "", kind = KeyKind.BACKSPACE)
            ),
            listOf(
                KeySpec(lettersLabel, "", lettersLabel, "", weight = 1.15f, kind = KeyKind.SYMBOLS_TOGGLE),
                KeySpec("☺\n$comma", comma, "☺\n$comma", comma, listOf("☺"), weight = 0.9f, kind = KeyKind.EMOJI_COMMA),
                KeySpec(symbolsLabel, "", symbolsLabel, "", weight = 1.15f, kind = KeyKind.SYMBOLS_TOGGLE),
                d("0", "٠").copy(weight = 2.1f),
                KeySpec("=", "=", "=", "=", listOf("≠")),
                KeySpec(".", ".", ".", ".", listOf(":"), weight = 0.75f),
                KeySpec("↵", "\n", "↵", "\n", weight = 1.0f, kind = KeyKind.ENTER)
            )
        )
    }

    fun getRowsFor(
        language: KeyboardLanguage,
        layer: KeyboardLayer,
        showNumberRow: Boolean,
        isSearchField: Boolean = false,
        numberRowStyle: NumberRowStyle = NumberRowStyle.WESTERN
    ): List<List<KeySpec>> {
        if (layer == KeyboardLayer.NUMPAD) {
            return numpadRows(language, numberRowStyle)
        }
        val core = when (layer) {
            KeyboardLayer.SYMBOLS_1 -> symbols1Rows.map { row ->
                row.map { key ->
                    if (key.output == "?") {
                        val question = if (language == KeyboardLanguage.ARABIC) "؟" else "?"
                        key.copy(label = question, output = question, shiftLabel = question, shiftOutput = question)
                    } else key
                }
            }
            KeyboardLayer.SYMBOLS_2 -> symbols2Rows
            KeyboardLayer.NUMPAD -> emptyList()
            KeyboardLayer.LETTERS -> {
                val base = assetLetterRows[language]?.let { rows ->
                    if (language == KeyboardLanguage.ARABIC) ensureBackspaceKey(rows)
                    else ensureShiftKey(ensureBackspaceKey(rows))
                } ?: when (language) {
                    KeyboardLanguage.ARABIC -> arabicRowsNormal
                    KeyboardLanguage.ENGLISH -> englishRows
                    KeyboardLanguage.FRENCH -> frenchRows
                    KeyboardLanguage.SPANISH -> spanishRows
                    KeyboardLanguage.TURKISH -> turkishRows
                }
                if (showNumberRow) {
                    val activeNumbers = when (numberRowStyle) {
                        NumberRowStyle.ARABIC_EASTERN -> numberRowArabic
                        NumberRowStyle.WESTERN -> numberRow
                    }
                    listOf(activeNumbers) + base
                } else {
                    base
                }
            }
        }
        return addDefaultLongPressVariants(core + listOf(bottomRow(language, layer, isSearchField)), language, layer)
    }
}
