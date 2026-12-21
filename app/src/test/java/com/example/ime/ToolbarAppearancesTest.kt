package com.example.ime

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import com.example.data.model.KeyButtonShape
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.KeyboardToolbarButtonStyle
import com.example.data.model.ThemeMode
import com.example.data.model.ToolbarStyleCategory
import com.example.data.model.ToolbarStyleFamily
import com.example.data.model.ToolbarVisibilityConfig
import com.example.data.model.ToolbarAction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ToolbarAppearancesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun fiftyDistinctAppearancesHaveStableIdsAndReadableIcons() {
        val newStyles = KeyboardToolbarButtonStyle.entries.filter { it.appearance != null }
        assertEquals(50, newStyles.size)
        assertEquals(70, KeyboardToolbarButtonStyle.entries.size)
        assertEquals(70, KeyboardToolbarButtonStyle.entries.map { it.id }.distinct().size)
        assertEquals(50, newStyles.map { it.appearance!!.family to it.appearance.colorArgb }.distinct().size)
        assertEquals(ToolbarStyleFamily.entries.toSet(), newStyles.map { it.appearance!!.family }.toSet())
        assertEquals(ToolbarStyleCategory.entries.toSet(), newStyles.map { it.appearance!!.category }.toSet())
        for (style in KeyboardToolbarButtonStyle.entries) assertEquals(style, KeyboardToolbarButtonStyle.fromId(style.id))
        assertEquals(KeyboardToolbarButtonStyle.BLUE_CIRCLES, KeyboardToolbarButtonStyle.fromId("unknown"))
        for (background in listOf(0xFF181A20, 0xFFF7F7F7)) {
            for (accent in listOf(0xFFFFFFFF, 0xFF497DE0)) {
                val palette = KeyboardThemeConfig(themeMode = ThemeMode.CUSTOM, backgroundArgb = background,
                    keyArgb = background, specialKeyArgb = background, textArgb = 0xFFFFFFFF,
                    accentArgb = accent, keyShape = KeyButtonShape.ROUNDED).resolvePalette(false)
                for (style in newStyles) for (active in listOf(false, true)) {
                    val bg = extraToolbarFill(style, palette, active).compositeOver(palette.background)
                    val foreground = toolbarStyleContentColor(style, palette, active = active).compositeOver(bg)
                    val a = foreground.luminance(); val b = bg.luminance()
                    val ratio = (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
                    assertTrue("${style.id} active=$active background=$background contrast=$ratio", ratio >= 4.5f)
                }
            }
        }
    }

    @Test fun selectedAppearanceSurvivesSettingsBackupAndProfile() = runBlocking {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext<Context>())
        val old = settings.exportSettingsJson(JSONObject())
        try {
            val chosen = KeyboardToolbarButtonStyle.FACET_EMERALD
            settings.updateSizeConfig { it.copy(toolbarButtonStyle = chosen) }
            assertEquals(chosen, SettingsRepository(ApplicationProvider.getApplicationContext()).sizeConfigFlow.first().toolbarButtonStyle)
            val snapshot = settings.exportSettingsJson(JSONObject())
            settings.saveKeyboardProfile("toolbar appearance test")
            settings.updateSizeConfig { it.copy(toolbarButtonStyle = KeyboardToolbarButtonStyle.CLASSIC) }
            settings.applyKeyboardProfile("toolbar appearance test")
            assertEquals(chosen, settings.sizeConfigFlow.first().toolbarButtonStyle)
            settings.updateSizeConfig { it.copy(toolbarButtonStyle = KeyboardToolbarButtonStyle.SOFT_SAGE) }
            settings.importSettingsJson(snapshot)
            assertEquals(chosen, settings.sizeConfigFlow.first().toolbarButtonStyle)
        } finally { settings.importSettingsJson(old, replace = true) }
    }

    @Test fun chooseNewStyleFromCategoryInKeyboard() {
        var config by mutableStateOf(KeyboardSizeConfig())
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(panel = KeyboardPanel.TOOLBAR_CUSTOMIZE),
                    themeConfig = KeyboardThemeConfig(), sizeConfig = config,
                    onUpdateSizeConfig = { config = it(config) }, clipboardItems = emptyList(), isPreviewMode = false,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {}, onPanelChange = {},
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithTag("toolbar_customize_list").performScrollToNode(hasTestTag("toolbar_style_category_MODERN"))
        compose.onNodeWithTag("toolbar_style_category_MODERN").performClick()
        compose.onNodeWithTag("toolbar_styles_list").performScrollToNode(hasTestTag("toolbar_style_facet_emerald"))
        compose.onNodeWithTag("toolbar_style_facet_emerald").performClick()
        compose.runOnIdle { assertEquals(KeyboardToolbarButtonStyle.FACET_EMERALD, config.toolbarButtonStyle) }
    }
    @Test fun botAssistantRemainsUsableWithDifferentStylesAndCustomIcon() {
        var state by mutableStateOf(KeyboardUiState())
        var config by mutableStateOf(KeyboardSizeConfig(toolbarButtonStyle = KeyboardToolbarButtonStyle.INK_ROYAL))
        val toolbar = ToolbarVisibilityConfig(iconOverrides = mapOf(ToolbarAction.BOTS.id to toolbarIconChoices.first().id))
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = state, themeConfig = KeyboardThemeConfig(), sizeConfig = config,
                    toolbarConfig = toolbar, clipboardItems = emptyList(), isPreviewMode = true,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {},
                    onPanelChange = { state = state.copy(panel = it) },
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithContentDescription("AI Bots Assistant").performClick()
        compose.onNodeWithTag("bot_assistant_active_indicator", useUnmergedTree = true).assertExists()
        compose.runOnIdle {
            assertEquals(KeyboardPanel.BOTS, state.panel)
            config = config.copy(toolbarButtonStyle = KeyboardToolbarButtonStyle.PEARL_ICE)
        }
        compose.onNodeWithContentDescription("AI Bots Assistant").performClick()
        compose.onNodeWithTag("bot_assistant_active_indicator", useUnmergedTree = true).assertDoesNotExist()
        compose.runOnIdle { assertEquals(KeyboardPanel.KEYS, state.panel) }
    }

}
