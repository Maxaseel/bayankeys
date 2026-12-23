package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import com.example.data.local.TranscriptionHistoryEntity
import com.example.data.remote.TranscriptCue
import com.example.ui.TranscriptionUiState
import com.example.ui.TranscriptionInputFile
import com.example.ui.TranscriptionFileStatus
import com.example.ui.TranscriptionPhase
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TranscriptionScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun inputShowsRecordingAndAllowsStartingSelectedFiles() {
        val file = TranscriptionInputFile(Uri.parse("content://test/audio"), "meeting.wav", 100, null)
        var started = false
        compose.setContent {
            MaterialTheme {
                Workspace(TranscriptionUiState(hasSavedApiKey = true, selectedFiles = listOf(file),
                    batch = listOf(TranscriptionFileStatus(file, TranscriptionPhase.READY))), onStart = { started = true })
            }
        }
        compose.onNodeWithText("Add a recording").assertIsDisplayed()
        compose.onNodeWithText("Choose files").assertIsDisplayed()
        compose.onNodeWithText("Record audio").assertIsDisplayed()
        compose.onNodeWithText("Selected files").assertExists()
        compose.onNodeWithText("Start transcription").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(true, started) }
    }

    @Test fun transcriptionSettingsChangeLanguageAndFormatting() {
        var state by mutableStateOf(TranscriptionUiState(hasSavedApiKey = true))
        compose.setContent {
            MaterialTheme {
                Workspace(state,
                    onLanguage = { state = state.copy(selectedLanguageCode = it) },
                    onSmart = { state = state.copy(smartFormatEnabled = it) },
                    onPunctuation = { state = state.copy(punctuateEnabled = it) },
                    onParagraphs = { state = state.copy(paragraphsEnabled = it) })
            }
        }
        compose.onNodeWithText("Transcription language").assertDoesNotExist()
        compose.onNodeWithText("Options").performScrollTo().performClick()
        compose.onNodeWithTag("transcription_language").performScrollTo().assertTextContains("Automatic").performClick()
        compose.onNodeWithText("Arabic").performClick()
        compose.runOnIdle { assertEquals("ar", state.selectedLanguageCode) }
        compose.onNodeWithTag("transcription_language").assertTextContains("Arabic")
        for (tag in listOf("transcription_smart_format", "transcription_punctuation", "transcription_paragraphs")) {
            compose.onNodeWithTag(tag).performScrollTo().assertIsOn().performClick()
            compose.onNodeWithTag(tag).assertIsOff()
        }
        compose.runOnIdle {
            assertEquals(false, state.smartFormatEnabled)
            assertEquals(false, state.punctuateEnabled)
            assertEquals(false, state.paragraphsEnabled)
        }
        compose.onNodeWithText("Hide").performScrollTo().performClick()
        compose.onNodeWithText("Options").performScrollTo().performClick()
        compose.onNodeWithTag("transcription_language").performScrollTo().assertTextContains("Arabic")
        compose.onNodeWithTag("transcription_smart_format").performScrollTo().assertIsOff()
    }

    @Test fun arabicSettingsExplainWhenChangesTakeEffect() {
        var selected: String? = null
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    Workspace(TranscriptionUiState(isTranscribing = true), arabic = true,
                        onLanguage = { selected = it })
                }
            }
        }
        compose.onNodeWithText("الخيارات").performScrollTo().performClick()
        compose.onNodeWithText("لغة التفريغ").assertExists()
        compose.onNodeWithText("تُطبّق تغييرات اللغة والتنسيق على التفريغ التالي.").assertExists()
        compose.onNodeWithTag("transcription_language").performScrollTo().performClick()
        compose.onNodeWithText("العربية").performClick()
        compose.runOnIdle { assertEquals("ar", selected) }
    }

    @Test fun historyOptionsKeepChatActionAvailable() {
        val entry = TranscriptionHistoryEntity(1, "Meeting", 1, "en", "Hello", "[]")
        var opened = ""
        compose.setContent {
            MaterialTheme { Workspace(TranscriptionUiState(history = listOf(entry)), onChat = { opened = it }) }
        }
        compose.onNodeWithText("History").performClick()
        compose.onNodeWithTag("transcription_page").performTouchInput { swipeUp(); swipeUp() }
        compose.onNodeWithContentDescription("Transcript options").assertIsDisplayed().performClick()
        compose.onNodeWithText("Chat with transcript").performClick()
        compose.runOnIdle { assertEquals("Hello", opened) }
    }

    @Test fun historyCanFilterByTranscriptContentAndToggleFavorite() {
        val first = TranscriptionHistoryEntity(1, "Meeting", 1, "ar", "تفاصيل الموعد", "[]")
        val second = TranscriptionHistoryEntity(2, "Lecture", 2, "ar", "الكيمياء", "[]")
        var favored: Long? = null
        compose.setContent {
            MaterialTheme {
                Workspace(TranscriptionUiState(history = listOf(first, second)), { favored = it })
            }
        }
        compose.onNodeWithText("History").performClick()
        compose.onNodeWithText("Search file names or transcripts").performTextInput("الموعد")
        compose.onNodeWithText("Meeting").assertExists()
        compose.onNodeWithText("Lecture").assertDoesNotExist()
        compose.onNodeWithTag("transcription_page").performTouchInput { swipeUp(); swipeUp() }
        compose.onNodeWithContentDescription("Add favorite").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1L, favored) }
    }

    @Test fun resultStartsWithTextAndShowsTimestampsOnlyOnRequest() {
        val transcript = TranscriptionHistoryEntity(7, "audio.wav", 1, "en", "Hello world", "[]")
        val state = TranscriptionUiState(
            currentTranscript = transcript,
            cues = listOf(TranscriptCue("First cue", 1000, 2000, null))
        )
        compose.setContent { MaterialTheme { Workspace(state) } }

        compose.onNodeWithText("Hello world").assertIsDisplayed()
        compose.onNodeWithText("First cue").assertDoesNotExist()
        compose.onNodeWithText("Show timestamps").performScrollTo().performClick()
        compose.onNodeWithText("00:00:01,000 · Timing").assertExists()
        compose.onNodeWithText("Hide timestamps").performScrollTo().performClick()
        compose.onNodeWithText("00:00:01,000 · Timing").assertDoesNotExist()
    }

    @Test fun historyCanOpenSubtitleImportWithoutASavedTranscript() {
        compose.setContent { MaterialTheme { Workspace(TranscriptionUiState()) } }
        compose.onNodeWithText("History").performClick()
        compose.onNodeWithText("Import SRT to translate").performScrollTo().performClick()
        compose.onNodeWithText("Choose an SRT file").assertIsDisplayed()
    }

    @Test fun captionTextCanBeEditedAndCancelledFromTimedReview() {
        val transcript = TranscriptionHistoryEntity(7, "audio.wav", 1, "en", "Hello world", "[]")
        val state = TranscriptionUiState(currentTranscript = transcript,
            cues = listOf(TranscriptCue("Hello world", 1000, 2000, null)))
        var saved: Pair<Int, String>? = null
        compose.setContent { MaterialTheme { Workspace(state, onCueText = { i, text -> saved = i to text; true }) } }
        compose.onNodeWithText("Show timestamps").performScrollTo().performClick()
        compose.onNodeWithTag("transcription_page").performTouchInput { swipeUp() }
        compose.onNodeWithTag("edit_caption_0").assertIsDisplayed().performClick()
        compose.onNodeWithTag("caption_text_editor").assertTextContains("Hello world").performTextClearance()
        compose.onNodeWithTag("caption_text_editor").performTextInput("Corrected line")
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(null, saved) }
        compose.onNodeWithTag("edit_caption_0").assertIsDisplayed().performClick()
        compose.onNodeWithTag("caption_text_editor").performTextClearance()
        compose.onNodeWithTag("caption_text_editor").performTextInput("Corrected line")
        compose.onNodeWithTag("save_caption_text").performClick()
        compose.runOnIdle { assertEquals(0 to "Corrected line", saved) }
        compose.onNodeWithText("00:00:01,000 · Timing").assertExists()
    }

    @Test fun arabicNavigationAndImportAreAvailableInRtl() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme { Workspace(TranscriptionUiState(), arabic = true) }
            }
        }
        compose.onNodeWithText("أضف تسجيلاً").assertIsDisplayed()
        compose.onNodeWithText("اختيار ملفات").assertIsDisplayed()
        compose.onNodeWithText("السجل").performClick()
        compose.onNodeWithText("استيراد ملف SRT للترجمة").performScrollTo().performClick()
        compose.onNodeWithText("اختيار ملف SRT").assertIsDisplayed()
    }

    @Test fun expandedEditorKeepsChangesAndSavesTheEditedTranscript() {
        val transcript = TranscriptionHistoryEntity(7, "audio.wav", 1, "ar", "Hello world", "[]")
        var saved = ""
        compose.setContent {
            MaterialTheme { Workspace(TranscriptionUiState(currentTranscript = transcript), onEdited = { saved = it }) }
        }
        compose.onNodeWithText("Edit").assertIsDisplayed().performClick()
        compose.onNodeWithTag("compact_transcript_editor").performScrollTo().performTextInputSelection(TextRange(5))
        compose.onNodeWithContentDescription("Expand transcript editor").performClick()
        compose.onNodeWithTag("expanded_transcript_editor").assertTextContains("Hello world")
        compose.onNodeWithTag("expanded_transcript_editor").assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(5)))
        compose.onNodeWithTag("expanded_transcript_editor").performTextInput(" beautiful")
        compose.onNodeWithContentDescription("Collapse transcript editor").performClick()
        compose.onNodeWithTag("compact_transcript_editor").assertTextContains("Hello beautiful world")
        compose.onNodeWithContentDescription("Expand transcript editor").performClick()
        compose.onNodeWithTag("expanded_transcript_save").performClick()
        compose.runOnIdle { assertEquals("Hello beautiful world", saved) }
    }

    @Test fun correctionShowsBothVersionsBeforeSave() {
        var saved = false
        val state = TranscriptionUiState(
            pendingCorrectedTranscriptSourceId = 1,
            pendingCorrectedTranscript = "The corrected version.",
            originalForComparison = "Original version"
        )
        compose.setContent { MaterialTheme { Workspace(state, onSave = { saved = true }) } }
        compose.onNodeWithText("Original version").assertExists()
        compose.onNodeWithText("The corrected version.").assertExists()
        compose.runOnIdle { assertEquals(false, saved) }
        compose.onNodeWithText("Save copy to history").performClick()
        compose.runOnIdle { assertEquals(true, saved) }
    }

    @androidx.compose.runtime.Composable
    private fun Workspace(
        state: TranscriptionUiState,
        onFavorite: (Long) -> Unit = {},
        onSave: () -> Unit = {},
        onEdited: (String) -> Unit = {},
        onCueText: (Int, String) -> Boolean = { _, _ -> true },
        onLanguage: (String?) -> Unit = {},
        onSmart: (Boolean) -> Unit = {},
        onPunctuation: (Boolean) -> Unit = {},
        onParagraphs: (Boolean) -> Unit = {},
        onStart: () -> Unit = {},
        onChat: (String) -> Unit = {},
        arabic: Boolean = false
    ) {
        TranscriptionScreen(
            isAr = arabic, state = state, onSelectFiles = {}, onTranscribe = onStart, onRetryFailed = {},
            onCancelBatch = {}, onIdentifySpeakers = {}, onSetLanguage = onLanguage, onSetSmartFormat = onSmart,
            onSetPunctuate = onPunctuation, onSetParagraphs = onParagraphs,
            onToggleFavorite = onFavorite, onRenameSpeaker = { _, _ -> },
            onSaveCueTiming = { _, _, _ -> true }, onSaveCueText = onCueText, onResetCueTimings = {}, onDeleteHistory = {}, onSelectHistory = {},
            onSetMaxWordsPerLine = {}, onSaveEditedTranscript = { _, text -> onEdited(text) }, onSaveCorrectedAlternative = { _, _ -> onSave() },
            onDiscardCorrectedAlternative = {}, onCorrectedAlternativeSaveAcknowledged = {}, onOpenProviderSettings = {},
            onChatWithTranscript = { _, text -> onChat(text) }, onProofreadTranscript = { _, _, _ -> }, onClearMessage = {},
            onCompletionNoticeConsumed = {}
        )
    }
}
