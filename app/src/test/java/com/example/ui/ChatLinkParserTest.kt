package com.example.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatLinkParserTest {
    @Test
    fun `normalizes scheme and surrounding whitespace`() {
        assertEquals("https://example.com/path", ChatLinkParser.normalize("  example.com/path  "))
        assertEquals("https://example.com/path", ChatLinkParser.normalize("https://example.com/path "))
        assertEquals("", ChatLinkParser.normalize("example .com"))
    }

    @Test
    fun `removes sentence punctuation from a detected url`() {
        val text = ChatLinkParser.inlineMarkdown("راجع https://example.com/docs.")
        val annotation = text.getStringAnnotations(ChatLinkParser.annotationTag(), 6, text.length).single()
        assertEquals("https://example.com/docs", annotation.item)
        assertTrue(text.text.endsWith('.'))
    }

    @Test
    fun `supports markdown link labels and adds https`() {
        val text = ChatLinkParser.inlineMarkdown("[افتح الموقع](www.example.com)")
        assertEquals("افتح الموقع", text.text)
        val annotation = text.getStringAnnotations(ChatLinkParser.annotationTag(), 0, text.length).single()
        assertEquals("https://www.example.com", annotation.item)
    }

    @Test
    fun `does not annotate email local part as a web link`() {
        val text = ChatLinkParser.inlineMarkdown("تواصل مع user@example.com")
        assertTrue(text.getStringAnnotations(ChatLinkParser.annotationTag(), 0, text.length).isEmpty())
    }

    @Test
    fun `does not make inline code URLs clickable`() {
        val text = ChatLinkParser.inlineMarkdown("اكتب `https://example.com` ثم افتح https://example.org")
        val annotations = text.getStringAnnotations(ChatLinkParser.annotationTag(), 0, text.length)
        assertEquals(1, annotations.size)
        assertEquals("https://example.org", annotations.single().item)
    }
}
