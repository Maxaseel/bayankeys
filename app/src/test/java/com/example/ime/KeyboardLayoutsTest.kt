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
        assertEquals(listOf("−", "4", "5", "6", "↹"), rows[1].map { it.label })
        assertEquals(listOf("*", "7", "8", "9", "⌫"), rows[2].map { it.label })
        assertEquals(listOf("أ ب ج", "،", "٣٢١؟", "0", "=", ".", "↵"), rows[3].map { it.label })
        assertEquals("\t", rows[1].last().output)
        assertEquals("\n", rows[3].last().output)
    }

    @Test
    fun `number pad can use eastern arabic digits and letters layout exposes a number pad key`() {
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
        assertTrue(letterRows.last().any { it.kind == KeyKind.NUMBER_PAD_TOGGLE })
        assertTrue(letterRows.last().any { it.kind == KeyKind.LANGUAGE_SWITCH })
    }
}
