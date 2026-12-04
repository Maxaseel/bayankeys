package com.example.ui

import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatAttachmentTextExtractorTest {
    @Test
    fun readsUtf8TextAndRemovesBom() {
        val bytes = "\uFEFFمرحباً بالعالم".toByteArray(StandardCharsets.UTF_8)
        val result = ByteArrayInputStream(bytes).use(ChatAttachmentTextExtractor::readUtf8)
        assertEquals("مرحباً بالعالم", result)
    }

    @Test
    fun capsOversizedTextAndAddsNotice() {
        val input = "x".repeat(ChatAttachmentTextExtractor.MAX_TEXT_CHARS + 7)
        val result = ByteArrayInputStream(input.toByteArray(StandardCharsets.UTF_8))
            .use(ChatAttachmentTextExtractor::readUtf8)
        assertTrue(result.startsWith("x".repeat(ChatAttachmentTextExtractor.MAX_TEXT_CHARS)))
        assertTrue(result.contains("[تنبيه:"))
        assertTrue(result.contains("12000"))
    }
}
