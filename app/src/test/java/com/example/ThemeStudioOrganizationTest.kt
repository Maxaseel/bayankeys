package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.data.model.BuiltinBotAction
import com.example.data.model.GradualPasteConfig
import com.example.data.model.ImportedFont
import com.example.data.model.KeyboardLanguage
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.KeyboardThemePresets
import com.example.data.model.UserKeyboardTheme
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

    @Test fun fontSettingsListImportedFontsAndSelectChosenFont() {
        var selected = ""
        var removed = ""
        compose.setContent {
            MaterialTheme {
                ThemeStudioScreen(
                    isAr = false, initialSection = "APPEARANCE", initialGroup = "font",
                    themeConfig = KeyboardThemeConfig(), userKeyboardThemes = emptyList(),
                    importedFonts = listOf(ImportedFont("one", "My first font"), ImportedFont("two", "My second font")),
                    onSelectFont = { selected = it },
                    onDeleteFont = { removed = it },
                    sizeConfig = KeyboardSizeConfig(), toolbarConfig = ToolbarVisibilityConfig(),
                    builtinBotOrder = BuiltinBotAction.entries, builtinBotHidden = emptySet(),
                    gradualPasteConfig = GradualPasteConfig(), enabledLanguages = listOf(KeyboardLanguage.ARABIC),
                    previewState = KeyboardUiState(), clipboardItems = emptyList(), passwordEntries = emptyList(),
                    onSetThemeMode = {}, onApplyPreset = {}, onUpdateKeyboardBackground = { _, _, _ -> },
                    onSaveUserKeyboardTheme = { _, _ -> }, onApplyUserKeyboardTheme = {}, onDeleteUserKeyboardTheme = {},
                    onUpdateCustomColors = { _, _, _, _, _, _, _ -> }, onUpdateSizeConfig = {},
                    onUpdateToolbarConfig = {}, onUpdateBuiltinBotOrder = {}, onUpdateBuiltinBotHidden = {},
                    onSetKeyShape = {}, onSetFontStyle = {}, onUpdateGradualPasteConfig = {}, onToggleLanguage = {},
                    onPreviewSwitchLanguage = {}, onPreviewShift = {}, onPreviewSymbols = {}, onPreviewPanel = {}
                )
            }
        }
        compose.onNodeWithText("Import fonts").assertExists()
        compose.onNodeWithText("My second font").performClick()
        compose.runOnIdle { assertEquals("two", selected) }
        compose.onNodeWithContentDescription("Remove My second font").performClick()
        compose.onNodeWithText("Remove").performClick()
        compose.runOnIdle { assertEquals("two", removed) }
    }

    @Test fun searchRevealsTheRequestedPresetWithoutApplyingIt() {
        val preset = KeyboardThemePresets.all.last()
        var applied = false
        compose.setContent {
            MaterialTheme {
                ThemeStudioScreen(
                    isAr = false, initialSection = "APPEARANCE", initialGroup = "presets",
                    initialItem = "preset:${preset.id}",
                    themeConfig = KeyboardThemeConfig(), userKeyboardThemes = emptyList(),
                    sizeConfig = KeyboardSizeConfig(), toolbarConfig = ToolbarVisibilityConfig(),
                    builtinBotOrder = BuiltinBotAction.entries, builtinBotHidden = emptySet(),
                    gradualPasteConfig = GradualPasteConfig(), enabledLanguages = listOf(KeyboardLanguage.ARABIC),
                    previewState = KeyboardUiState(), clipboardItems = emptyList(), passwordEntries = emptyList(),
                    onSetThemeMode = {}, onApplyPreset = { applied = true }, onUpdateKeyboardBackground = { _, _, _ -> },
                    onSaveUserKeyboardTheme = { _, _ -> }, onApplyUserKeyboardTheme = {}, onDeleteUserKeyboardTheme = {},
                    onUpdateCustomColors = { _, _, _, _, _, _, _ -> }, onUpdateSizeConfig = {},
                    onUpdateToolbarConfig = {}, onUpdateBuiltinBotOrder = {}, onUpdateBuiltinBotHidden = {},
                    onSetKeyShape = {}, onSetFontStyle = {}, onUpdateGradualPasteConfig = {}, onToggleLanguage = {},
                    onPreviewSwitchLanguage = {}, onPreviewShift = {}, onPreviewSymbols = {}, onPreviewPanel = {}
                )
            }
        }
        compose.onNodeWithTag("settings_search_target").assertIsDisplayed()
        compose.runOnIdle { assertFalse(applied) }
    }

    @Test fun searchRevealsAUserThemeByItsId() {
        val saved = UserKeyboardTheme(id = "abc", name = "Saved work", config = KeyboardThemeConfig())
        compose.setContent {
            MaterialTheme {
                ThemeStudioScreen(
                    isAr = false, initialSection = "MY_THEMES", initialGroup = "saved_themes",
                    initialItem = "user_theme:abc", themeConfig = KeyboardThemeConfig(), userKeyboardThemes = listOf(saved),
                    sizeConfig = KeyboardSizeConfig(), toolbarConfig = ToolbarVisibilityConfig(),
                    builtinBotOrder = BuiltinBotAction.entries, builtinBotHidden = emptySet(),
                    gradualPasteConfig = GradualPasteConfig(), enabledLanguages = listOf(KeyboardLanguage.ARABIC),
                    previewState = KeyboardUiState(), clipboardItems = emptyList(), passwordEntries = emptyList(),
                    onSetThemeMode = {}, onApplyPreset = {}, onUpdateKeyboardBackground = { _, _, _ -> },
                    onSaveUserKeyboardTheme = { _, _ -> }, onApplyUserKeyboardTheme = {}, onDeleteUserKeyboardTheme = {},
                    onUpdateCustomColors = { _, _, _, _, _, _, _ -> }, onUpdateSizeConfig = {},
                    onUpdateToolbarConfig = {}, onUpdateBuiltinBotOrder = {}, onUpdateBuiltinBotHidden = {},
                    onSetKeyShape = {}, onSetFontStyle = {}, onUpdateGradualPasteConfig = {}, onToggleLanguage = {},
                    onPreviewSwitchLanguage = {}, onPreviewShift = {}, onPreviewSymbols = {}, onPreviewPanel = {}
                )
            }
        }
        compose.onNodeWithTag("settings_search_target").assertIsDisplayed()
        compose.onNodeWithText("Saved work").assertExists()
    }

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
        compose.onNodeWithTag("app_choose_toolbar_icon_customize").performScrollTo().performClick()
        compose.onNodeWithTag("app_toolbar_icon_picker").performScrollToNode(hasTestTag("app_toolbar_icon_choice_more_horiz"))
        compose.onNodeWithTag("app_toolbar_icon_choice_more_horiz").performClick()
        compose.runOnIdle { assertEquals("more_horiz", toolbar.iconOverrides["control:customize"]) }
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

    @Test fun searchOpensTheMatchedCollapsedGroup() {
        compose.setContent {
            MaterialTheme {
                ThemeStudioScreen(
                    isAr = false, initialSection = "KEYBOARD", initialGroup = "paste",
                    themeConfig = KeyboardThemeConfig(), userKeyboardThemes = emptyList(),
                    sizeConfig = KeyboardSizeConfig(), toolbarConfig = ToolbarVisibilityConfig(),
                    builtinBotOrder = BuiltinBotAction.entries, builtinBotHidden = emptySet(),
                    gradualPasteConfig = GradualPasteConfig(), enabledLanguages = listOf(KeyboardLanguage.ARABIC),
                    previewState = KeyboardUiState(), clipboardItems = emptyList(), passwordEntries = emptyList(),
                    onSetThemeMode = {}, onApplyPreset = {}, onUpdateKeyboardBackground = { _, _, _ -> },
                    onSaveUserKeyboardTheme = { _, _ -> }, onApplyUserKeyboardTheme = {}, onDeleteUserKeyboardTheme = {},
                    onUpdateCustomColors = { _, _, _, _, _, _, _ -> }, onUpdateSizeConfig = {},
                    onUpdateToolbarConfig = {}, onUpdateBuiltinBotOrder = {}, onUpdateBuiltinBotHidden = {},
                    onSetKeyShape = {}, onSetFontStyle = {}, onUpdateGradualPasteConfig = {}, onToggleLanguage = {},
                    onPreviewSwitchLanguage = {}, onPreviewShift = {}, onPreviewSymbols = {}, onPreviewPanel = {}
                )
            }
        }
        compose.onNodeWithTag("theme_group_paste").assertIsDisplayed()
        compose.onNodeWithText("Word Speed").assertExists()
        compose.onNodeWithTag("theme_group_paste").performClick()
        compose.onNodeWithText("Word Speed").assertDoesNotExist()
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
