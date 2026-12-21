package com.example.data.remote

import com.example.data.model.AiProviderConfig
import com.example.data.model.TranslationProviderType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class SrtTranslationTest {
    @Test fun fallbackPreservesTimingNumbersMarkupEncodingAndLineEndings() = runBlocking {
        val raw = "  5\r\n00:00:01,001  -->  00:00:02,003 X1:3 X2:4\r\n  <i>Hello</i>\r\nworld\n\r\n8\n00:00:04.777 --> 00:00:06.000\nBye"
        val encoding = SubtitleEncoding(Charsets.UTF_16LE, byteArrayOf(0xFF.toByte(), 0xFE.toByte()))
        val (original, detectedEncoding) = SubtitleEncoding.decode(encoding.encode(raw))
        val originalDocument = SrtDocument.parse(original)
        val requests = mutableListOf<TranslationProviderType>()
        val completed = translateSrt(originalDocument, listOf(
            AiProviderConfig(translationProvider = TranslationProviderType.GOOGLE_TRANSLATE),
            AiProviderConfig(translationProvider = TranslationProviderType.USE_AI)
        ), translate = { source, provider ->
            requests += provider.translationProvider
            assertFalse(source.contains("-->"))
            assertFalse(source.contains("<i>"))
            if (provider.translationProvider == TranslationProviderType.GOOGLE_TRANSLATE) error("Mock provider rejection")
            source.replace("Hello", "أهلاً").replace("world", "بالعالم").replace("Bye", "وداعاً")
        })
        val expected = raw.replace("Hello", "أهلاً").replace("world", "بالعالم").replace("Bye", "وداعاً")
        assertTrue(completed.usedFallback)
        assertEquals(listOf(TranslationProviderType.GOOGLE_TRANSLATE, TranslationProviderType.USE_AI), requests)
        assertArrayEquals(encoding.encode(expected), detectedEncoding.encode(completed.content))
    }

    @Test fun markerDamageRetriesIsolatedTextWithoutChangingCaptionBoundaries() = runBlocking {
        val source = SrtDocument.parse("1\n00:00:00,001 --> 00:00:00,999\nfirst\nsecond\n")
        val result = translateSrt(source, listOf(AiProviderConfig()), translate = { text, _ ->
            when (text) {
                "first" -> "premier"
                "second" -> "deuxième"
                else -> "The translator damaged the markers."
            }
        })
        assertFalse(result.usedFallback)
        assertEquals("1\n00:00:00,001 --> 00:00:00,999\npremier\ndeuxième\n", result.content)
    }

    @Test fun malformedFileIsRejectedBeforeTranslation() {
        assertThrows(IllegalArgumentException::class.java) {
            SrtDocument.parse("1\n00:00:00,001 --> 00:00:00,999\nfirst\n2\n00:00:01,000 --> 00:00:02,000\nsecond\n")
        }
    }

    @Test fun failedTranslationDoesNotProducePartialExport() = runBlocking {
        val source = SrtDocument.parse("1\n00:00:00,001 --> 00:00:00,999\nOne\n")
        val failure = runCatching { translateSrt(source, listOf(AiProviderConfig()), { _, _ -> error("Mock failure") }) }
        assertTrue(failure.exceptionOrNull() is SrtTranslationFailure)
    }
}
