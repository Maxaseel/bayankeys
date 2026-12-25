package com.example.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlideWordMatcherTest {
    @Test fun repeatedLettersAndCrossedKeysAreMatchedWithoutChangingEndpoints() {
        val words = listOf("hello" to 200, "help" to 190, "hero" to 100)
        assertEquals("hello", GlideWordMatcher.rank("helo", words) { it }.first())
        assertEquals("hello", GlideWordMatcher.rank("helko", words) { it }.first())
        assertTrue(GlideWordMatcher.rank("xyz", words) { it }.isEmpty())
    }

    @Test fun usesNormalizationAndFrequencyToRankArabicWords() {
        val words = listOf("أمل" to 200, "امل" to 20, "سلام" to 250)
        val matches = GlideWordMatcher.rank("امل", words) { it.replace('أ', 'ا') }
        assertEquals(listOf("أمل", "امل"), matches)
    }
}
