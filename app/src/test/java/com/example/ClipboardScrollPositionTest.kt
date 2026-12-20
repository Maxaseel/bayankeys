package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import com.example.data.local.ClipboardEntity
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.ime.BayanKeyboardView
import com.example.ime.KeyboardPanel
import com.example.ime.KeyboardUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ClipboardScrollPositionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun restoresRecentClipsPositionWhenClipboardReopens() {
        val clips = List(12) { ClipboardEntity(id = it.toLong() + 1, text = "Recent clip $it") }
        var state by mutableStateOf(KeyboardUiState(panel = KeyboardPanel.CLIPBOARD))
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = state, themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    clipboardItems = clips, isPreviewMode = true,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {},
                    onPanelChange = { state = state.copy(panel = it) },
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        val recent = compose.onNodeWithTag("clipboard_recent_strip")
        fun scrollPosition() = recent.fetchSemanticsNode().config[SemanticsProperties.HorizontalScrollAxisRange].value()
        recent.performScrollToIndex(6)
        val savedPosition = scrollPosition()
        assertTrue(savedPosition > 0f)
        compose.onNodeWithContentDescription("Close Clipboard").performClick()
        recent.assertDoesNotExist()
        compose.runOnIdle { state = state.copy(panel = KeyboardPanel.CLIPBOARD) }
        assertEquals(savedPosition, scrollPosition(), 0f)
    }
}
