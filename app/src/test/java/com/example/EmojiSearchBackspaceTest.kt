package com.example

import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.ime.BayanKeyboardView
import com.example.ime.KeyboardPanel
import com.example.ime.KeyboardUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EmojiSearchBackspaceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun emojiTapSendsCompleteSequenceThroughCommitCallback() {
        val inserted = mutableListOf<String>()
        val typed = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(panel = KeyboardPanel.EMOJI, decorationStyleIndex = 41, decorationEnabled = true),
                    themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    clipboardItems = emptyList(), isPreviewMode = true,
                    onKeyText = { typed.add(it) }, onCommitEmoji = { inserted.add(it) },
                    onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {}, onSwitchLanguage = {},
                    onEnter = {}, onSuggestionClick = {}, onProofreadClick = {}, onTranslateClick = {},
                    onSelectTranslateTarget = {}, onUndoAiClick = {}, onPanelChange = {},
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithText("\u2764\uFE0F").performClick()
        compose.runOnIdle {
            assertEquals(listOf("\u2764\uFE0F"), inserted)
            assertEquals(emptyList<String>(), typed)
        }
    }

    @Test fun panelDeleteEditsSearchUntilSearchCloses() {
        var editorDeletes = 0
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.ENGLISH) }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MaterialTheme {
                    BayanKeyboardView(
                        state = KeyboardUiState(panel = KeyboardPanel.EMOJI),
                        themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                        clipboardItems = emptyList(), isPreviewMode = true,
                        onKeyText = {}, onBackspace = { editorDeletes++ }, onShiftToggle = {}, onSymbolsToggle = {},
                        onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                        onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {}, onPanelChange = {},
                        onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                    )
                }
            }
        }
        val search = compose.onNodeWithContentDescription("Search emoji")
        search.performClick()
        compose.onNodeWithText("z").performClick()
        compose.onNodeWithText("x").performClick()
        compose.onNodeWithText("zx").assertExists()

        val delete = compose.onNodeWithContentDescription("Delete from search")
        delete.performClick()
        compose.onNodeWithText("zx").assertDoesNotExist()
        compose.onNodeWithContentDescription("Hide search keys").performClick()
        compose.onNodeWithText("z").assertExists()
        delete.performClick()
        compose.onNodeWithText("Search emoji").assertExists()
        delete.performClick()
        compose.runOnIdle { assertEquals(0, editorDeletes) }

        search.performClick()
        compose.onNodeWithContentDescription("Delete").performClick()
        compose.runOnIdle { assertEquals(1, editorDeletes) }
    }
}
