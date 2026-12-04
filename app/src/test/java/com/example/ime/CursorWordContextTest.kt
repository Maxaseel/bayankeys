package com.example.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CursorWordContextTest {
    @Test
    fun `joins word fragments around a cursor in the middle of a word`() {
        val context = CursorWordContext.from(
            beforeCursor = "مرحبا يا يح",
            afterCursor = "يى في البيت",
        )

        assertEquals("يحيى", context.currentWord)
        assertEquals("يحي", context.query)
        assertEquals(listOf("مرحبا", "يا"), context.wordsBeforeCurrentWord)
    }

    @Test
    fun `keeps numeric and sentence context before the cursor`() {
        val context = CursorWordContext.from(
            beforeCursor = "دفعت 7 أ",
            afterCursor = "لف اليوم",
        )

        assertEquals("ألف", context.currentWord)
        assertEquals("أ", context.query)
        assertEquals(listOf("دفعت", "7"), context.wordsBeforeCurrentWord)
        assertTrue(context.wordsBeforeCurrentWord.contains("7"))
    }

    @Test
    fun `cursor after a separator exposes the complete previous sentence context`() {
        val context = CursorWordContext.from(
            beforeCursor = "قال محمد ",
            afterCursor = "ثم عاد",
        )

        assertEquals("", context.currentWord)
        assertEquals(listOf("قال", "محمد"), context.wordsBeforeCurrentWord)
    }
}
