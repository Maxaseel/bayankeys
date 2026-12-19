package com.example.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicTextDecoratorTest {
    @Test
    fun styleZeroLeavesTextUnchanged() {
        assertEquals("زخرفة الكتابة", ArabicTextDecorator.transform("زخرفة الكتابة", 0, emptyList()))
    }

    @Test
    fun archivedHeartStyleAddsItsDecorativeSeparator() {
        val styles = MutableList(8) { "" }
        styles[7] = "7- زِّخـ♥ـرفـ♥ـةّ آلَكـ♥ـتـ♥ـآبـ♥ـة"

        val result = ArabicTextDecorator.transform("زخرفة", 7, styles)

        assertNotEquals("زخرفة", result)
        assertTrue(result.contains("♥"))
    }

    @Test
    fun arabiziStyleTransliteratesArabicLettersAndPreservesSpaces() {
        val result = ArabicTextDecorator.transform("عربي جميل", 11, List(12) { "" })
        assertEquals("3rby jmyl", result)
    }

    @Test
    fun nonArabicTextIsKeptInArabiziStyle() {
        assertEquals("hello!", ArabicTextDecorator.transform("hello!", 11, emptyList()))
    }
}
