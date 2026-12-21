package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.test.performTextInput
import com.example.data.local.TranscriptionHistoryEntity
import com.example.ui.TranscriptionUiState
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
        compose.onNodeWithContentDescription("Add favorite").performClick()
        compose.runOnIdle { assertEquals(1L, favored) }
    }

    @Test fun expandedEditorKeepsChangesAndSavesTheEditedTranscript() {
        val transcript = TranscriptionHistoryEntity(7, "audio.wav", 1, "ar", "Hello world", "[]")
        var saved = ""
        compose.setContent {
            MaterialTheme { Workspace(TranscriptionUiState(currentTranscript = transcript), onEdited = { saved = it }) }
        }
        compose.onNodeWithTag("transcription_page").performTouchInput { swipeUp(); swipeUp() }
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
        onEdited: (String) -> Unit = {}
    ) {
        TranscriptionScreen(
            isAr = false, state = state, onSelectFiles = {}, onTranscribe = {}, onRetryFailed = {},
            onCancelBatch = {}, onIdentifySpeakers = {}, onToggleFavorite = onFavorite, onRenameSpeaker = { _, _ -> },
            onSaveCueTiming = { _, _, _ -> true }, onResetCueTimings = {}, onDeleteHistory = {}, onSelectHistory = {},
            onSetMaxWordsPerLine = {}, onSaveEditedTranscript = { _, text -> onEdited(text) }, onSaveCorrectedAlternative = { _, _ -> onSave() },
            onDiscardCorrectedAlternative = {}, onCorrectedAlternativeSaveAcknowledged = {}, onOpenProviderSettings = {},
            onChatWithTranscript = { _, _ -> }, onProofreadTranscript = { _, _, _ -> }, onClearMessage = {},
            onCompletionNoticeConsumed = {}
        )
    }
}
