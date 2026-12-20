package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.data.model.BuiltinBotAction
import com.example.data.model.GradualPasteConfig
import com.example.data.model.KeyboardLanguage
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.ToolbarVisibilityConfig
import com.example.ime.KeyboardUiState
import com.example.ui.screens.ThemeStudioScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ThemeStudioOrganizationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun categoriesAndCollapsibleSectionsKeepSettingsSeparate() {
        var size by mutableStateOf(KeyboardSizeConfig())
        var toolbar by mutableStateOf(ToolbarVisibilityConfig())
        var appearanceOpens = 0
        compose.setContent {
            MaterialTheme {
                ThemeStudioScreen(
                    isAr = false, themeConfig = KeyboardThemeConfig(), userKeyboardThemes = emptyList(),
                    sizeConfig = size, toolbarConfig = toolbar,
                    builtinBotOrder = BuiltinBotAction.entries, builtinBotHidden = emptySet(),
                    gradualPasteConfig = GradualPasteConfig(), enabledLanguages = listOf(KeyboardLanguage.ARABIC),
                    previewState = KeyboardUiState(), clipboardItems = emptyList(), passwordEntries = emptyList(),
                    onSetThemeMode = {}, onApplyPreset = {}, onUpdateKeyboardBackground = { _, _, _ -> },
                    onSaveUserKeyboardTheme = { _, _ -> }, onApplyUserKeyboardTheme = {}, onDeleteUserKeyboardTheme = {},
                    onUpdateCustomColors = { _, _, _, _, _, _, _ -> }, onUpdateSizeConfig = { size = it(size) },
                    onUpdateToolbarConfig = { toolbar = it(toolbar) }, onUpdateBuiltinBotOrder = {}, onUpdateBuiltinBotHidden = {},
                    onSetKeyShape = {}, onSetFontStyle = {}, onUpdateGradualPasteConfig = {}, onToggleLanguage = {},
                    onPreviewSwitchLanguage = {}, onPreviewShift = {}, onPreviewSymbols = {}, onPreviewPanel = {},
                    onOpenAppAppearance = { appearanceOpens++ }
                )
            }
        }
        compose.onNodeWithTag("theme_live_preview").assertDoesNotExist()
        compose.onNodeWithTag("theme_group_presets").assertExists()
        compose.onNodeWithTag("theme_group_size").assertDoesNotExist()
        compose.onNodeWithTag("open_app_appearance").performClick()
        compose.runOnIdle { assertEquals(1, appearanceOpens) }
        compose.onNodeWithTag("theme_group_presets").performClick()
        compose.onNodeWithText("Custom").assertExists()
        compose.onNodeWithTag("theme_group_presets").performClick()
        compose.onNodeWithText("Custom").assertDoesNotExist()
        compose.onNodeWithTag("theme_section_keyboard").performClick()
        compose.onNodeWithTag("theme_group_presets").assertDoesNotExist()
        compose.onNodeWithTag("theme_group_size").performClick()
        compose.onNode(hasText("Keyboard Height", substring = true)).assertExists()
        compose.onNode(hasText("Toolbar Icon Size", substring = true)).assertDoesNotExist()
        compose.onNodeWithTag("theme_group_size").performClick()
        compose.onNodeWithTag("theme_group_input").performClick()
        compose.onNodeWithText("Show Top Number Row").performClick()
        compose.runOnIdle { assertFalse(size.showNumberRow) }
        compose.onNodeWithTag("theme_group_input").performClick()
        compose.onNodeWithText("Show Top Number Row").assertDoesNotExist()
        compose.onNodeWithTag("theme_section_toolbar").performClick()
        compose.onNodeWithTag("theme_group_toolbar").performClick()
        compose.onNode(hasText("Toolbar Icon Size", substring = true)).assertExists()
        compose.onNode(hasText("Keyboard Height", substring = true)).assertDoesNotExist()
        compose.onNodeWithTag("app_choose_toolbar_icon_proofread").performScrollTo().performClick()
        compose.onNodeWithTag("app_toolbar_icon_choice_edit").performClick()
        compose.runOnIdle { assertEquals("edit", toolbar.iconOverrides["proofread"]) }
        compose.onNodeWithTag("app_visibility_proofread").performScrollTo().performClick()
        compose.runOnIdle { assertFalse(toolbar.isVisible(com.example.data.model.ToolbarAction.PROOFREAD)) }
        compose.onNodeWithTag("app_visibility_proofread").performClick()
        compose.runOnIdle { assertEquals(true, toolbar.isVisible(com.example.data.model.ToolbarAction.PROOFREAD)) }
        compose.onNodeWithTag("theme_studio_settings_list").performTouchInput { swipeUp(); swipeUp() }
        compose.onNodeWithTag("theme_section_appearance").performClick()
        compose.onNodeWithTag("theme_group_presets").assertIsDisplayed()
        compose.onNodeWithTag("theme_section_my_themes").performClick()
        compose.onNodeWithTag("theme_group_saved_themes").performClick()
        compose.onNodeWithText("No saved themes yet. Create your first theme here.").assertExists()
        compose.onNodeWithTag("theme_preview_toggle").performClick()
        compose.onNodeWithTag("theme_live_preview").assertExists()
        compose.onNodeWithTag("theme_preview_toggle").performClick()
        compose.onNodeWithTag("theme_live_preview").assertDoesNotExist()
    }

    @Test fun themeNameSurvivesCollapsingTheForm() {
        var savedName = ""
        compose.setContent {
            MaterialTheme {
                ThemeStudioScreen(
                    isAr = false, themeConfig = KeyboardThemeConfig(), userKeyboardThemes = emptyList(),
                    sizeConfig = KeyboardSizeConfig(), toolbarConfig = ToolbarVisibilityConfig(),
                    builtinBotOrder = BuiltinBotAction.entries, builtinBotHidden = emptySet(),
                    gradualPasteConfig = GradualPasteConfig(), enabledLanguages = listOf(KeyboardLanguage.ARABIC),
                    previewState = KeyboardUiState(), clipboardItems = emptyList(), passwordEntries = emptyList(),
                    onSetThemeMode = {}, onApplyPreset = {}, onUpdateKeyboardBackground = { _, _, _ -> },
                    onSaveUserKeyboardTheme = { name, _ -> savedName = name }, onApplyUserKeyboardTheme = {}, onDeleteUserKeyboardTheme = {},
                    onUpdateCustomColors = { _, _, _, _, _, _, _ -> }, onUpdateSizeConfig = {},
                    onUpdateToolbarConfig = {}, onUpdateBuiltinBotOrder = {}, onUpdateBuiltinBotHidden = {},
                    onSetKeyShape = {}, onSetFontStyle = {}, onUpdateGradualPasteConfig = {}, onToggleLanguage = {},
                    onPreviewSwitchLanguage = {}, onPreviewShift = {}, onPreviewSymbols = {}, onPreviewPanel = {}
                )
            }
        }
        compose.onNodeWithTag("theme_section_my_themes").performClick()
        compose.onNodeWithTag("theme_group_save_theme").performClick()
        compose.onNodeWithText("Theme name").performTextInput("My style")
        compose.onNodeWithTag("theme_group_save_theme").performClick()
        compose.onNodeWithTag("theme_group_save_theme").performClick()
        compose.onNodeWithText("Save theme").performClick()
        compose.runOnIdle { assertEquals("My style", savedName) }
    }
}
