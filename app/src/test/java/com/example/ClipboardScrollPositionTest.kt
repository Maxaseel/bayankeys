package com.example

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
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
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ClipboardScrollPositionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun searchAndCloseStayOnRightAndSearchStillWorksInBothLanguages() {
        var language by mutableStateOf("ar")
        var state by mutableStateOf(KeyboardUiState(panel = KeyboardPanel.CLIPBOARD))
        val clips = listOf(ClipboardEntity(id = 1, text = "Alpha note"), ClipboardEntity(id = 2, text = "Beta note"))
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag(language)) }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MaterialTheme {
                    Box(Modifier.width(320.dp)) {
                        BayanKeyboardView(
                            state = state, themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                            clipboardItems = clips, isPreviewMode = true,
                            onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                            onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                            onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {},
                            onPanelChange = { state = state.copy(panel = it) },
                            onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {},
                            onClipboardSearchVisibleChange = { state = state.copy(isClipboardSearchVisible = it) },
                            onClipboardSearchQueryChange = { state = state.copy(clipboardSearchQuery = it) }
                        )
                    }
                }
            }
        }
        fun assertRightSide(searchDescription: String, fieldTag: String) {
            val field = compose.onNodeWithTag(fieldTag).fetchSemanticsNode().boundsInRoot
            val search = compose.onNodeWithContentDescription(searchDescription).fetchSemanticsNode().boundsInRoot
            val close = compose.onNodeWithContentDescription("Close Clipboard").fetchSemanticsNode().boundsInRoot
            assertTrue("Field should remain usable in $language", field.width > 32f)
            assertTrue("Search should be to the right of the field in $language", search.left >= field.right)
            assertTrue("Close should be to the right of search in $language", close.left >= search.right)
        }
        for (locale in listOf("ar", "en")) {
            compose.runOnIdle { language = locale }
            assertRightSide("البحث في الحافظة", "clipboard_header_title")
            compose.onNodeWithContentDescription("البحث في الحافظة").performClick()
            assertRightSide("إغلاق البحث", "clipboard_search_input")
            compose.onNodeWithTag("clipboard_search_input").performTextInput("Alpha")
            compose.runOnIdle { assertEquals("Alpha", state.clipboardSearchQuery) }
            compose.onNodeWithContentDescription("إغلاق البحث").performClick()
            compose.runOnIdle {
                assertEquals("", state.clipboardSearchQuery)
                assertTrue(!state.isClipboardSearchVisible)
            }
        }
        compose.onNodeWithContentDescription("Close Clipboard").performClick()
        compose.runOnIdle { assertEquals(KeyboardPanel.KEYS, state.panel) }
    }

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
