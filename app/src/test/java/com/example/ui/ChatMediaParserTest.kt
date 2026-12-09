package com.example.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMediaParserTest {
    @Test
    fun `renders duplicate direct and markdown image URLs once`() {
        val parts = splitChatResponseMedia(
            "![first](https://cdn.example/image.png)\nhttps://cdn.example/image.png"
        )

        assertEquals(1, parts.count { it.imageSource != null })
        assertEquals("https://cdn.example/image.png", parts.single { it.imageSource != null }.imageSource)
    }

    @Test
    fun `extracts an image URL embedded in ordinary prose`() {
        val parts = splitChatResponseMedia("Here is the generated result: https://cdn.example/image.webp?size=large")

        assertEquals(1, parts.count { it.imageSource != null })
        assertEquals("https://cdn.example/image.webp?size=large", parts.single { it.imageSource != null }.imageSource)
    }

    @Test
    fun `renders duplicate data image markdown once`() {
        val source = "data:image/png;base64,iVBORw0KGgoAAA"
        val parts = splitChatResponseMedia("![first]($source)\n![again]($source)")

        assertEquals(1, parts.count { it.imageSource != null })
        assertTrue(parts.none { it.text?.contains("![again]") == true })
    }

    @Test
    fun `extracts custom image field and avoids repeating matching markdown`() {
        val source = "https://cdn.example/out.webp"
        val parts = splitChatResponseMedia(
            "{\"image_url\":\"$source\"}\n![generated]($source)"
        )

        assertEquals(1, parts.count { it.imageSource != null })
        assertTrue(parts.none { it.text?.contains("image_url") == true })
    }

    @Test
    fun `extracts nested image URL field`() {
        val source = "https://cdn.example/nested.png"
        val parts = splitChatResponseMedia("{\"image_url\":{\"url\":\"$source\"}}")

        assertEquals(1, parts.count { it.imageSource == source })
    }

    @Test
    fun `converts base64 image data from custom field`() {
        val base64 = "iVBORw0KGgo" + "A".repeat(140)
        val parts = splitChatResponseMedia("{\"image_base64\":\"$base64\"}")

        assertEquals(1, parts.count { it.imageSource == "data:image/png;base64,$base64" })
    }

    @Test
    fun `recognizes raw base64 image payload`() {
        val base64 = "iVBORw0KGgo" + "A".repeat(140)
        val parts = splitChatResponseMedia(base64)

        assertEquals(1, parts.count { it.imageSource?.startsWith("data:image/png;base64,") == true })
    }

    @Test
    fun `keeps ordinary text unchanged`() {
        val text = "A normal assistant response without an image."

        assertEquals(listOf(ChatResponsePart(text = text)), splitChatResponseMedia(text))
    }

    @Test
    fun `opens text file links as text links rather than images`() {
        val parts = splitChatResponseMedia("[configuration](https://example.com/settings.json)")

        assertEquals(1, parts.size)
        assertEquals("https://example.com/settings.json", parts.single().textFileSource)
        assertEquals(null, parts.single().imageSource)
    }
}
