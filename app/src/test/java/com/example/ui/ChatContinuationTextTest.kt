package com.example.ui

import org.junit.Assert.assertEquals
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
}
