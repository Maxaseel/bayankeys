package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.TargetTranslateLanguage
import com.example.ime.BayanKeyboardView
import com.example.ime.KeyboardPanel
import com.example.ime.KeyboardUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
class TranslationRecentPanelTest {
    @get:Rule val compose = createComposeRule()

    @Test fun recentTargetCanBeReusedAndUpdatesAfterSelection() {
        var state by mutableStateOf(KeyboardUiState(panel = KeyboardPanel.TRANSLATE_TARGET, targetTranslateLang = TargetTranslateLanguage.FRENCH))
        var selected: TargetTranslateLanguage? = null
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag("ar")) }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MaterialTheme {
                    BayanKeyboardView(
                        state = state, themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                        clipboardItems = emptyList(), isPreviewMode = true,
                        onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                        onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                        onTranslateClick = {}, onUndoAiClick = {},
                        onSelectTranslateTarget = { selected = it; state = state.copy(targetTranslateLang = it, panel = KeyboardPanel.KEYS) },
                        onPanelChange = { state = state.copy(panel = it) },
                        onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                    )
                }
            }
        }
        compose.onNodeWithText("الأخيرة:").assertExists()
        val recentBounds = compose.onNodeWithTag("translation_recent_target").fetchSemanticsNode().boundsInRoot
        val searchBounds = compose.onNodeWithTag("translation_language_search").fetchSemanticsNode().boundsInRoot
        assertEquals(searchBounds.center.y, recentBounds.center.y, 1f)
        assertTrue("Recent shortcut should sit to the right of search in Arabic", recentBounds.left >= searchBounds.right)
        compose.onNode(hasText("French") and hasAnyAncestor(hasTestTag("translation_recent_target")), useUnmergedTree = true).assertExists()
        val frenchCard = compose.onNodeWithTag("translation_target_fr").fetchSemanticsNode().boundsInRoot
        val arabicCard = compose.onNodeWithTag("translation_target_ar").fetchSemanticsNode().boundsInRoot
        assertEquals(arabicCard.center.y, frenchCard.center.y, 1f)
        assertTrue("The most recent language should appear in the right-hand card", frenchCard.left >= arabicCard.right)
        compose.onNodeWithTag("translation_recent_target").performClick()
        compose.runOnIdle {
            assertEquals(TargetTranslateLanguage.FRENCH, selected)
            assertEquals(KeyboardPanel.KEYS, state.panel)
            state = state.copy(panel = KeyboardPanel.TRANSLATE_TARGET)
        }
        compose.onNodeWithTag("translation_target_ar").performClick()
        compose.runOnIdle {
            assertEquals(TargetTranslateLanguage.ARABIC, selected)
            state = state.copy(panel = KeyboardPanel.TRANSLATE_TARGET)
        }
        compose.onNode(hasText("Arabic") and hasAnyAncestor(hasTestTag("translation_recent_target")), useUnmergedTree = true).assertExists()
        val newRecentCard = compose.onNodeWithTag("translation_target_ar").fetchSemanticsNode().boundsInRoot
        val nextCard = compose.onNodeWithTag("translation_target_en").fetchSemanticsNode().boundsInRoot
        assertEquals(nextCard.center.y, newRecentCard.center.y, 1f)
        assertTrue("The new recent language should move to the right-hand card", newRecentCard.left >= nextCard.right)
        compose.onNodeWithContentDescription("Show language search keys").performClick()
        compose.onNodeWithTag("translation_recent_row").assertDoesNotExist()
        compose.onNodeWithContentDescription("Hide search keys").performClick()
        compose.onNodeWithTag("translation_recent_target").assertExists()
    }

    @Test fun targetLanguagePersistsAcrossRepositoryInstances() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SettingsRepository(context).setTargetTranslateLanguage(TargetTranslateLanguage.JAPANESE)
        assertEquals(TargetTranslateLanguage.JAPANESE, SettingsRepository(context).aiConfigFlow.first().defaultTargetLanguage)
    }
}
