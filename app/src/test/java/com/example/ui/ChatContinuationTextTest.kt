package com.example.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatContinuationTextTest {
    @Test
    fun removesRepeatedOpeningPhraseWithoutAddingSeparator() {
        assertEquals(
            "The answer continues here.",
            mergeChatContinuation("The answer", "answer continues here.")
        )
    }

    @Test
    fun removesRepeatedTrailingLineBeforeAppendingNextLine() {
        assertEquals(
            "First line.\nSecond line.\nThird line.",
            mergeChatContinuation("First line.\nSecond line.", "Second line.\nThird line.")
        )
    }

    @Test
    fun appendsNewTextExactlyAsGenerated() {
        assertEquals(
            "This is complete. And more follows.",
            mergeChatContinuation("This is complete.", " And more follows.")
        )
    }

    @Test
    fun continuationPromptIdentifiesExactCutoffAndForbidsRepeatingOpenStructures() {
        val prompt = buildChatContinuationPrompt("المستخدم: أنشئ ملفاً", "<root>\n```kotlin\nfun main() {")

        assertEquals(1, Regex("<<<BEGIN_PREVIOUS_RESPONSE>>>").findAll(prompt).count())
        assertEquals(1, Regex("<<<END_PREVIOUS_RESPONSE>>>").findAll(prompt).count())
        assertTrue(prompt.contains("تابع مباشرة من بعد آخر محرف"))
        assertTrue(prompt.contains("دون إعادة فتحها"))
        assertTrue(prompt.contains("<<<BEGIN_PREVIOUS_RESPONSE>>>\n<root>\n```kotlin\nfun main() {\n<<<END_PREVIOUS_RESPONSE>>>"))
    }

    @Test
    fun removesRepeatedXmlTagAndCodeBraceAtCutoff() {
        assertEquals("<root><item>value</item>", mergeChatContinuation("<root><item>", "<item>value</item>"))
        assertEquals("fun main() {\n  println(1)\n}", mergeChatContinuation("fun main() {", "{\n  println(1)\n}"))
    }

    @Test
    fun removesAnExactlyRepeatedShortBoundaryWord() {
        assertEquals("Keep going with it works", mergeChatContinuation("Keep going with it", "it works"))
    }

    @Test
    fun preservesLongPriorResponseWhenRemovingRepeatedBoundary() {
        val original = "Earlier content. ".repeat(50_000) + "Final answer"
        val merged = mergeChatContinuation(original, "answer continues here")

        assertEquals(original + " continues here", merged)
    }

    @Test
    fun removesRepeatedMarkdownFenceWithoutAddingAnotherOpeningFence() {
        assertEquals("```kotlin\nprintln(1)\n```", mergeChatContinuation("```kotlin", "```kotlin\nprintln(1)\n```"))
    }
}
