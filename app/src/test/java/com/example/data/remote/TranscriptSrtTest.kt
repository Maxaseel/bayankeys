package com.example.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranscriptSrtTest {
    private fun words(vararg values: Triple<String, Double, Double>): String =
        values.joinToString(prefix = "{\"words\":[", postfix = "]}") { (word, start, end) ->
            "{\"word\":\"$word\",\"punctuated_word\":\"$word\",\"start\":$start,\"end\":$end}"
        }

    @Test fun captionEditsKeepTimingSpeakersWhitespaceAndExportAcrossReloads() {
        val data = """[{"word":"First","start":0.1,"end":0.5,"speaker":0},
            {"word":"line.","start":0.5,"end":1.0,"speaker":0},
            {"word":"Second","start":2.0,"end":2.5,"speaker":1},
            {"word":"line","start":2.5,"end":3.0,"speaker":1}]"""
        val original = "First line.\n\nSecond line"
        val timings = """{"limit":7,"times":{"0":[200,1200]}}"""
        val (text, saved) = editTranscriptCue(data, 7, original, 4000, timings, 0, "Corrected first line!")!!
        assertEquals("Corrected first line!\n\nSecond line", text)
        val cues = reviewTranscriptCues(data, 7, text, 4000, saved)
        assertEquals(listOf("Corrected first line!", "Second line"), cues.map { it.text })
        assertEquals(listOf(200L, 2000L), cues.map { it.startMs })
        assertEquals(listOf(1200L, 3000L), cues.map { it.endMs })
        assertEquals(listOf(0, 1), cues.map { it.speaker })
        assertTrue(exportTranscriptCues(cues).contains("00:00:00,200 --> 00:00:01,200\nCorrected first line!"))
        val (twice, savedAgain) = editTranscriptCue(data, 7, text, 4000, saved, 1, "Last")!!
        assertEquals("Corrected first line!\n\nLast", twice)
        val reset = JSONObject(savedAgain).apply { remove("times") }.toString()
        assertEquals(listOf(100L, 2000L), reviewTranscriptCues(data, 7, twice, 4000, reset).map { it.startMs })
        assertNull(editTranscriptCue(data, 7, twice, 4000, savedAgain, 1, "  "))
        assertNull(editTranscriptCue(data, 7, twice, 4000, savedAgain, 2, "missing"))
    }

    @Test fun groupsWordsAtConfiguredMaximum() {
        val result = buildTranscriptSrt(words(
            Triple("One", 0.0, 0.2), Triple("two", 0.2, 0.4), Triple("three.", 0.4, 0.7), Triple("Four", 0.8, 1.0)
        ), 2)
        assertEquals("1\n00:00:00,000 --> 00:00:00,400\nOne two\n\n2\n00:00:00,400 --> 00:00:00,700\nthree.\n\n3\n00:00:00,800 --> 00:00:01,000\nFour", result)
    }

    @Test fun punctuationEndsCaptionEarlyAndPreservesPunctuation() {
        val result = buildTranscriptSrt(words(
            Triple("Hello!", 0.1, 0.3), Triple("How", 0.4, 0.6), Triple("are", 0.6, 0.8), Triple("you؟", 0.8, 1.0)
        ), 7)
        assertEquals(2, result.split("\n\n").size)
        assertEquals("Hello!", result.substringBefore("\n\n").substringAfterLast("\n"))
        assertEquals("How are you؟", result.substringAfterLast("\n"))
    }

    @Test fun formatsMillisAndHours() {
        val result = buildTranscriptSrt(words(Triple("time", 3661.234, 3661.999)), 1)
        assertEquals("1\n01:01:01,234 --> 01:01:01,999\ntime", result)
    }

    @Test fun usesEditedTextWithOriginalWordTimingWindows() {
        val result = buildTranscriptSrt(
            words(Triple("Old", 0.0, 0.2), Triple("words", 0.2, 0.4)),
            2,
            "Edited phrase now"
        )
        assertEquals("1\n00:00:00,000 --> 00:00:00,200\nEdited phrase\n\n2\n00:00:00,200 --> 00:00:00,400\nnow", result)
    }

    @Test fun clampsMinimumAndMaximumWordLimits() {
        val data = words(Triple("a", 0.0, 0.1), Triple("b", 0.1, 0.2), Triple("c", 0.2, 0.3))
        assertEquals(3, buildTranscriptSrt(data, 0).split("\n\n").size)
        assertEquals(1, buildTranscriptSrt(data, 100).split("\n\n").size)
    }


    @Test fun createsFallbackCaptionsWhenWordTimingsAreMissing() {
        val result = buildTranscriptSrt("{}", 2, "One two three four", fallbackDurationMs = 4000)
        assertEquals(
            "1\n00:00:00,000 --> 00:00:02,000\nOne two\n\n2\n00:00:02,000 --> 00:00:04,000\nthree four",
            result
        )
    }

    @Test fun fallbackUsesEstimatedDurationAndHonorsLineLimit() {
        val result = buildTranscriptSrt("not-json", 1, "alpha beta")
        assertEquals(2, result.split("\n\n").size)
        assertEquals("00:00:00,000 --> 00:00:00,380", result.lines()[1])
        assertEquals("00:00:00,380 --> 00:00:00,760", result.substringAfter("\n\n").lines()[1])
    }

    @Test fun emptyOrMalformedWordsReturnEmptyString() {
        assertEquals("", buildTranscriptSrt("{\"words\":[]}", 5))
        assertEquals("", buildTranscriptSrt("not-json", 5))
    }
}
