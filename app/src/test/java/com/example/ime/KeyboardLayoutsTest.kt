package com.example.ime

import com.example.data.model.KeyboardLanguage
import com.example.data.model.NumberRowStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutsTest {
    @Test
    fun `number pad follows calculator layout with digits and arithmetic keys`() {
        val rows = KeyboardLayouts.getRowsFor(
            language = KeyboardLanguage.ARABIC,
            layer = KeyboardLayer.NUMPAD,
            showNumberRow = false,
            numberRowStyle = NumberRowStyle.WESTERN
        )

        assertEquals(4, rows.size)
        assertEquals(listOf("+", "1", "2", "3", "%"), rows[0].map { it.label })
        assertEquals(listOf("−", "4", "5", "6", "العربية"), rows[1].map { it.label })
        assertEquals(listOf("*", "7", "8", "9", "⌫"), rows[2].map { it.label })
        assertEquals(listOf("أ‌ب‌ج", "☺\n،", "٣٢١؟", "0", "=", ".", "↵"), rows[3].map { it.label })
        assertEquals(KeyKind.OPERATOR, rows[0].first().kind)
        assertEquals(KeyKind.OPERATOR, rows[0].last().kind)
        assertEquals(KeyKind.OPERATOR, rows[1].first().kind)
        assertEquals(KeyKind.OPERATOR, rows[2].first().kind)
        assertEquals(KeyKind.CHARACTER, rows[0][1].kind)
        assertEquals("(", rows[0].first().longPressChars.first())
        assertEquals("\$", rows[0].last().longPressChars.first())
        assertEquals(")", rows[1].first().longPressChars.first())
        assertEquals("/", rows[2].first().longPressChars.first())
        assertEquals("≠", rows[3][4].longPressChars.first())
        assertEquals(KeyboardLanguage.ARABIC.spaceLabel, rows[1].last().label)
        assertEquals(KeyKind.LANGUAGE_SWITCH, rows[1].last().kind)
        assertEquals("\n", rows[3].last().output)
    }

    @Test
    fun `number pad can use eastern arabic digits and symbol layouts expose number pad key`() {
        val rows = KeyboardLayouts.getRowsFor(
            language = KeyboardLanguage.ARABIC,
            layer = KeyboardLayer.NUMPAD,
            showNumberRow = false,
            numberRowStyle = NumberRowStyle.ARABIC_EASTERN
        )
        assertEquals(listOf("١", "٢", "٣"), rows[0].drop(1).take(3).map { it.label })

        val letterRows = KeyboardLayouts.getRowsFor(
            language = KeyboardLanguage.ARABIC,
            layer = KeyboardLayer.LETTERS,
            showNumberRow = false
        )
        assertTrue(letterRows.last().none { it.kind == KeyKind.NUMBER_PAD_TOGGLE })
        assertTrue(letterRows.last().any { it.kind == KeyKind.LANGUAGE_SWITCH })

        val symbolsRows = KeyboardLayouts.getRowsFor(
            language = KeyboardLanguage.ARABIC,
            layer = KeyboardLayer.SYMBOLS_1,
            showNumberRow = false
        )
        assertTrue(symbolsRows.last().any { it.kind == KeyKind.NUMBER_PAD_TOGGLE && it.label == "١٢\n٣٤" })

        val symbols2Rows = KeyboardLayouts.getRowsFor(
            language = KeyboardLanguage.ARABIC,
            layer = KeyboardLayer.SYMBOLS_2,
            showNumberRow = false
        )
        assertTrue(symbols2Rows.last().any { it.kind == KeyKind.NUMBER_PAD_TOGGLE })
    }
}
