package com.example.data.remote

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MessageContentParserTest {
    @Test
    fun `extracts text and thinking blocks from content array`() {
        val content = JSONArray()
            .put(JSONObject().put("type", "text").put("text", "Hello "))
            .put(JSONObject().put("type", "thinking").put("thinking", "brief thought"))
            .put(JSONObject().put("type", "text").put("text", "world"))
        val delta = JSONObject().put("content", content)

        assertEquals("Hello brief thoughtworld", normalizeApiMessageContent(delta.opt("content")))
    }

    @Test
    fun `parses JSON and Python-like stringified block arrays`() {
        val json = """[{"type":"text","text":"JSON text"},{"type":"thinking","thinking":"reason"}]"""
        val pythonLike = "[{'type': 'text', 'text': 'Python text'}, {'type': 'thinking', 'thinking': 'reason'}]"

        assertEquals("JSON textreason", normalizeApiMessageContent(json))
        assertEquals("Python textreason", normalizeApiMessageContent(pythonLike))
    }

    @Test
    fun `preserves ordinary strings unchanged`() {
        val content = "A normal model response with punctuation: [not structured]"

        assertEquals(content, normalizeApiMessageContent(content))
    }

    @Test
    fun `prefers final content over reasoning fields on provider messages`() {
        val message = JSONObject()
            .put("role", "assistant")
            .put("content", "النص المصحح")
            .put("reasoning_content", "تحليل داخلي لا يجب عرضه")
            .put("reasoning", "تحليل آخر")

        assertEquals("النص المصحح", normalizeApiMessageContent(message))
    }

    @Test
    fun `does not fall back to reasoning when a provider returns empty final content`() {
        listOf("", JSONObject.NULL).forEach { emptyContent ->
            val message = JSONObject()
                .put("content", emptyContent)
                .put("reasoning_content", "تحليل داخلي لا يجب عرضه")

            assertEquals("", normalizeApiMessageContent(message))
        }
    }

    @Test
    fun `preserves custom image URL fields in structured API content`() {
        val source = "https://cdn.example/image.png"
        val responseContent = JSONObject().put("image", JSONObject().put("url", source))
        val normalized = normalizeApiMessageContent(responseContent)
        val images = com.example.ui.splitChatResponseMedia(normalized).filter { it.imageSource != null }

        assertEquals(1, images.size)
        assertEquals(source, images.single().imageSource)
    }

    @Test
    fun `normalizes stringified custom image fields`() {
        val source = "https://cdn.example/created.webp"
        val raw = """{"image_url":{"url":"$source"}}"""
        val normalized = normalizeApiMessageContent(raw)

        assertTrue(normalized.contains(source))
        assertEquals(source, com.example.ui.splitChatResponseMedia(normalized).single { it.imageSource != null }.imageSource)
    }

    @Test
    fun `separates reasoning-only deltas even when no content property exists`() {
        val reason = JSONObject().put("reasoning_content", "working ")
        assertEquals(ProviderChatContent(reasoning = "working "), parseProviderChatContent(reason))
        reason.put("content", JSONObject.NULL)
        assertEquals(ProviderChatContent(reasoning = "working "), parseProviderChatContent(reason))
        reason.put("content", "the answer")
        assertEquals(ProviderChatContent("the answer", "working "), parseProviderChatContent(reason))
    }

    @Test
    fun `separates Claude and Gemini blocks and preserves generated images`() {
        val parts = """[{"type":"thinking","thinking":"first "},{"thought":true,"text":"second"},{"type":"text","text":"النتيجة"},{"image_url":{"url":"https://example.com/image.png"}}]"""
        val parsed = parseProviderChatContent(parts)
        assertEquals("first second", parsed.reasoning)
        assertEquals("النتيجة", parsed.answer.substringBefore('\n'))
        assertEquals("https://example.com/image.png",
            com.example.ui.splitChatResponseMedia(parsed.answer).single { it.imageSource != null }.imageSource)
    }

    @Test
    fun `does not display opaque reasoning details or duplicate a reasoning summary`() {
        val message = JSONObject("""{"content":"answer","reasoning":"summary","reasoning_details":[{"type":"reasoning.summary","text":"summary"},{"type":"reasoning.encrypted","data":"opaque"}]}""")
        assertEquals(ProviderChatContent("answer", "summary"), parseProviderChatContent(message))
        message.remove("reasoning")
        assertEquals(ProviderChatContent("answer", "summary"), parseProviderChatContent(message))
    }

}
