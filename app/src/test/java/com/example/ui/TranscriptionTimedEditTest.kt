package com.example.ui

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.BayanApplication
import com.example.data.local.TranscriptionHistoryEntity
import com.example.data.local.TranscriptionSettingsStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranscriptionTimedEditTest {
    @Test fun languageAndFormattingSettingsSurviveReopening() {
        val app = ApplicationProvider.getApplicationContext<BayanApplication>()
        val store = TranscriptionSettingsStore(app)
        val original = store.read()
        try {
            val model = TranscriptionViewModel(app)
            model.setLanguage("ar")
            model.setSmartFormatEnabled(false)
            model.setPunctuateEnabled(false)
            model.setParagraphsEnabled(false)
            val restored = TranscriptionViewModel(app).uiState.value
            assertEquals("ar", restored.selectedLanguageCode)
            assertFalse(restored.smartFormatEnabled)
            assertFalse(restored.punctuateEnabled)
            assertFalse(restored.paragraphsEnabled)
            model.setLanguage(null)
            assertNull(TranscriptionViewModel(app).uiState.value.selectedLanguageCode)
        } finally {
            store.setLanguage(original.languageCode)
            store.setSmartFormat(original.smartFormatEnabled)
            store.setPunctuate(original.punctuateEnabled)
            store.setParagraphs(original.paragraphsEnabled)
        }
    }

    @Test fun savingThenReopeningKeepsEditedCaptionAndManualTiming() {
        val app = ApplicationProvider.getApplicationContext<BayanApplication>()
        val dao = app.database.bayanDao()
        val words = """[{"word":"One.","start":0.1,"end":1.0},{"word":"Two","start":2.0,"end":3.0}]"""
        val id = runBlocking { dao.upsertTranscription(TranscriptionHistoryEntity(
            originalName = "synthetic.wav", language = "en", transcript = "One.\nTwo", wordsJson = words, durationMs = 4000
        )) }
        val model = TranscriptionViewModel(app)
        fun await(condition: () -> Boolean) {
            val until = System.nanoTime() + 8_000_000_000L
            while (!condition() && System.nanoTime() < until) {
                shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(10)
            }
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue("Timed out waiting for transcription state", condition())
        }
        try {
            model.selectHistory(id)
            await { model.uiState.value.currentTranscript?.id == id && model.uiState.value.cues.size == 2 }
            assertTrue(model.saveCueTiming(0, 200, 1200))
            assertTrue(model.saveCueText(0, "Several new words!"))
            await { runBlocking { dao.getTranscriptionById(id)?.transcript == "Several new words!\nTwo" } }
            await { model.uiState.value.cues.firstOrNull()?.startMs == 200L }
            val reopened = TranscriptionViewModel(app)
            reopened.selectHistory(id)
            await { reopened.uiState.value.cues.firstOrNull()?.text == "Several new words!" }
            assertEquals(200L, reopened.uiState.value.cues[0].startMs)
            assertEquals(1200L, reopened.uiState.value.cues[0].endMs)
            assertTrue(reopened.uiState.value.currentSrt!!.contains("Several new words!"))
            reopened.selectHistory(id)
            reopened.resetCueTimings()
            await { !reopened.uiState.value.hasTimingEdits }
            assertEquals(100L, reopened.uiState.value.cues[0].startMs)
            assertEquals("Several new words!", reopened.uiState.value.cues[0].text)
        } finally {
            runBlocking { dao.deleteTranscription(id) }
        }
    }
}
