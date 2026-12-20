package com.example.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThinkingParserTest {
    @Test
    fun `extracts tagged reasoning and following answer`() {
        val parsed = ThinkingParser.parse("<think>Need calculate.</think>Final answer is 42.")
        assertEquals("Need calculate.", parsed.thinking)
        assertEquals("Final answer is 42.", parsed.answer)
        assertTrue(!parsed.isThinking)
    }

    @Test
    fun `extracts text reasoning labels until final answer header`() {
        val parsed = ThinkingParser.parse("Reasoning:\nCheck the steps.\nFinal Answer:\n42")
        assertEquals("Check the steps.", parsed.thinking)
        assertEquals("42", parsed.answer)
        assertTrue(!parsed.isThinking)
    }

    @Test
    fun `extracts each supported plain text label`() {
        listOf("Thinking Process", "Thought", "Reasoning").forEach { label ->
            val parsed = ThinkingParser.parse("$label: inspect.\nAnswer: done")
            assertEquals("inspect.", parsed.thinking)
            assertEquals("done", parsed.answer)
        }
    }

    @Test
    fun `splits reasoning at a blank line`() {
        val parsed = ThinkingParser.parse("Thinking Process:\nInspect the image.\n\nHere is the answer.")
        assertEquals("Inspect the image.", parsed.thinking)
        assertEquals("Here is the answer.", parsed.answer)
    }

    @Test
    fun `splits concatenated asterisk separator and removes trailing parenthesis`() {
        val parsed = ThinkingParser.parse("Thought: I have checked the image)*أهلاً بك")
        assertEquals("I have checked the image", parsed.thinking)
        assertEquals("أهلاً بك", parsed.answer)
    }

    @Test
    fun `supports Thought label through end of streamed segment`() {
        val parsed = ThinkingParser.parse("Thought: Let me compare both options.")
        assertEquals("Let me compare both options.", parsed.thinking)
        assertEquals("", parsed.answer)
        assertTrue(parsed.isThinking)
    }

    @Test
    fun `does not leak partial Thinking Process header during streaming`() {
        val response = "Thinking Process:\nCompare the choices.\nFinal Answer:\nChoose A"
        for (index in 1.."Thinking Process:".length) {
            val prefix = response.substring(0, index)
            val parsed = ThinkingParser.parse(prefix)
            assertTrue("Leaked prefix: $prefix", !parsed.answer.contains("Thinking Process", ignoreCase = true))
        }
        val complete = ThinkingParser.parse(response)
        assertEquals("Compare the choices.", complete.thinking)
        assertEquals("Choose A", complete.answer)
    }
    @Test
    fun `separates table directly following think close tag and keeps final answer clean`() {
        val parsed = ThinkingParser.parse("<think>private reasoning</think>Intro | A | B |\n|---|---|---|\n|1|2|3|")
        assertEquals("private reasoning", parsed.thinking)
        assertEquals("Intro\n| A | B |\n|---|---|---|\n|1|2|3|", parsed.answer)
    }

    @Test
    fun `normalizes CRLF and trims whitespace around a final table`() {
        val parsed = ThinkingParser.parse("<think>thought</think>  \r\n| A | B |\r\n|---|---|\r\n|x|y|")
        assertEquals("| A | B |\n|---|---|\n|x|y|", parsed.answer)
    }

    @Test
    fun `removes every tagged reasoning block between answer fragments`() {
        val parsed = ThinkingParser.parse(
            "We<think>private thought one.</think> need respond<think>private thought two.</think> in Arabic."
        )
        assertEquals("private thought one.\n\nprivate thought two.", parsed.thinking)
        assertEquals("We need respond in Arabic.", parsed.answer)
        assertTrue(!parsed.isThinking)
    }

    @Test
    fun `keeps an incomplete final reasoning block out of the answer during streaming`() {
        val parsed = ThinkingParser.parse("Keep<think>first thought.</think> these words<think>still reasoning")
        assertEquals("first thought.\n\nstill reasoning", parsed.thinking)
        assertEquals("Keep these words", parsed.answer)
        assertTrue(parsed.isThinking)
    }

    @Test
    fun `withholds a partial think tag after a completed reasoning block`() {
        val parsed = ThinkingParser.parse("Answer<think>private.</think> continues<thi")
        assertEquals("private.", parsed.thinking)
        assertEquals("Answer continues", parsed.answer)
        assertTrue(parsed.isThinking)
    }

    @Test
    fun `removes a long reasoning copy repeated in the visible content`() {
        val thought = "The user just said مرحبا. I should respond in Arabic since that is the closest language."
        val parsed = ThinkingParser.parse(
            "<think>$thought</think>The user just said مرحبا. I should respond in Arabic since that is the closest language. مرحباً كيف يمكنني مساعدتك اليوم؟"
        )
        assertEquals("مرحباً كيف يمكنني مساعدتك اليوم؟", parsed.answer)
    }


    @Test
    fun `keeps the supplied narrative editing draft out of the Arabic answer during streaming`() {
        val draft = """
            The user wants me to reformat the text they provided. They want:
            1. Separate paragraphs
            2. Correct all spelling errors

            The text appears to be a transcript of a religious lecture.

            Let me carefully go through the text and:
            - Fix spelling and punctuation
            - Keep ALL content intact

            Key corrections needed:
            - "حنا"
        """.trimIndent()
        val answer = "أعوذ بالله من الشيطان الرجيم. بسم الله الرحمن الرحيم.\n\nنستكمل ما بدأنا به."
        val response = "$draft\n\n$answer"
        for (length in 1..draft.length) {
            assertEquals("Prefix $length", "", ThinkingParser.parse(response.take(length), streaming = true).answer)
        }
        val parsed = ThinkingParser.parse(response)
        assertEquals(draft, parsed.thinking)
        assertEquals(answer, parsed.answer)
    }

    @Test
    fun `final headings take precedence over blank lines and Markdown bullets`() {
        val draft = "Check the example.\n\n* One possible approach"
        val prefix = "**Reasoning:**\n$draft\n\n"
        assertEquals("", ThinkingParser.parse(prefix, streaming = true).answer)
        val parsed = ThinkingParser.parse(prefix + "**Final Answer:**\nThe answer.")
        assertEquals(draft, parsed.thinking)
        assertEquals("The answer.", parsed.answer)
    }

    @Test
    fun `preserves ordinary text that mentions a user's request or a reasoning heading`() {
        val answer = "The user wants me to use this exact sentence.\n\nThis is an answer."
        assertEquals(answer, ThinkingParser.parse(answer).answer)
        val lesson = "A lesson on problem solving\n\nReasoning: Compare the numbers."
        assertEquals(lesson, ThinkingParser.parse(lesson).answer)
    }

    @Test
    fun `keeps a reasoning-only response out of the reply and preserves a genuine shared prefix`() {
        val thought = "Compare the two routes and choose the fastest one if the buses are running."
        assertEquals("", ThinkingParser.parse("", providerReasoning = thought).answer)
        val answer = "Compare the two routes and choose the first if the buses are on strike."
        assertEquals(answer, ThinkingParser.parse(answer, providerReasoning = thought).answer)
    }

}
