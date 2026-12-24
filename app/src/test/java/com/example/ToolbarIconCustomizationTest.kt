package com.example

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.ToolbarAction
import com.example.data.model.ToolbarVisibilityConfig
import com.example.data.model.isQuickInputTool
import com.example.ime.BayanKeyboardView
import com.example.ime.CUSTOMIZE_TOOLBAR_ICON_KEY
import com.example.ime.KeyboardPanel
import com.example.ime.KeyboardUiState
import com.example.ime.toolbarIconChoices
import com.example.ime.toolbarIconFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ToolbarIconCustomizationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun everyMainActionAndControlCanBeHiddenOnTheKeyboard() {
        val controls = setOf("control:customize", "control:undo", "control:incognito")
        var config by mutableStateOf(ToolbarVisibilityConfig(hiddenActions = ToolbarAction.entries.toSet(), hiddenControls = controls))
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(canUndoAi = true), themeConfig = KeyboardThemeConfig(),
                    sizeConfig = KeyboardSizeConfig(incognitoMode = true), toolbarConfig = config,
                    clipboardItems = emptyList(), isPreviewMode = true,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onSelectTranslateTarget = {}, onUndoAiClick = {}, onPanelChange = {},
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        (controls + ToolbarAction.entries.map { "action:${it.id}" }).forEach {
            compose.onNodeWithTag("keyboard_toolbar_entry_$it").assertDoesNotExist()
        }
        compose.runOnIdle {
            config = config.withVisibility(ToolbarAction.CLIPBOARD, true)
                .withControlVisibility("control:customize", true)
        }
        compose.onNodeWithTag("keyboard_toolbar_entry_action:clipboard").assertExists()
        compose.onNodeWithTag("keyboard_toolbar_entry_control:customize").assertExists()
    }

    @Test fun botOrderSectionCanBeExpandedAndCollapsed() {
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(panel = KeyboardPanel.TOOLBAR_CUSTOMIZE),
                    themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    clipboardItems = emptyList(), isPreviewMode = true,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onSelectTranslateTarget = {}, onUndoAiClick = {}, onPanelChange = {},
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        val list = compose.onNodeWithTag("toolbar_customize_list")
        list.performScrollToNode(hasTestTag("builtin_bot_order_toggle"))
        compose.onNodeWithTag("builtin_bot_row_grammar").assertDoesNotExist()
        compose.onNodeWithTag("builtin_bot_order_toggle").performClick()
        compose.onNodeWithTag("builtin_bot_row_grammar").assertExists()
        compose.onNodeWithTag("builtin_bot_order_toggle").performClick()
        compose.onNodeWithTag("builtin_bot_row_grammar").assertDoesNotExist()
    }

    @Test fun previouslyFixedButtonsCanBeHiddenAndRestoredInKeyboardSettings() {
        var state by mutableStateOf(KeyboardUiState(panel = KeyboardPanel.TOOLBAR_CUSTOMIZE))
        var config by mutableStateOf(ToolbarVisibilityConfig(order = listOf(ToolbarAction.TRANSLATE, ToolbarAction.CLIPBOARD)))
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = state, themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    toolbarConfig = config, clipboardItems = emptyList(), isPreviewMode = true,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onSelectTranslateTarget = {}, onUndoAiClick = {},
                    onUpdateToolbarConfig = { config = it(config) },
                    onPanelChange = { state = state.copy(panel = it) },
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        val list = compose.onNodeWithTag("toolbar_customize_list")
        list.performScrollToNode(hasTestTag("keyboard_visibility_translate"))
        compose.onNodeWithTag("keyboard_visibility_translate").performClick()
        compose.runOnIdle { assertTrue(!config.isVisible(ToolbarAction.TRANSLATE)) }
        compose.onNodeWithTag("keyboard_visibility_translate").performClick()
        compose.runOnIdle { assertTrue(config.isVisible(ToolbarAction.TRANSLATE)) }
    }

    @Test fun chooseIndependentIconsAndRestoreDefault() {
        var state by mutableStateOf(KeyboardUiState(panel = KeyboardPanel.TOOLBAR_CUSTOMIZE))
        var config by mutableStateOf(ToolbarVisibilityConfig(order = listOf(ToolbarAction.TRANSLATE, ToolbarAction.CLIPBOARD)))
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = state, themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    toolbarConfig = config, clipboardItems = emptyList(), isPreviewMode = true,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onSelectTranslateTarget = {}, onUndoAiClick = {},
                    onUpdateToolbarConfig = { config = it(config) },
                    onPanelChange = { state = state.copy(panel = it) },
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        fun choose(action: String, choice: String) {
            compose.onNodeWithTag("toolbar_customize_list").performScrollToNode(hasTestTag("choose_toolbar_icon_$action"))
            compose.onNodeWithTag("choose_toolbar_icon_$action").performClick()
            compose.onNodeWithTag("toolbar_icon_picker").performScrollToNode(hasTestTag(choice))
            compose.onNodeWithTag(choice).performClick()
        }
        choose("translate", "toolbar_icon_option_grid")
        compose.runOnIdle {
            assertEquals("grid", config.iconOverrides[ToolbarAction.TRANSLATE.id])
            assertEquals(Icons.Rounded.GridView, toolbarIconFor(config.iconOverrides[ToolbarAction.TRANSLATE.id]))
            assertNull(config.iconOverrides[ToolbarAction.CLIPBOARD.id])
        }
        choose("clipboard", "toolbar_icon_option_mic")
        choose("customize", "toolbar_icon_option_more_horiz")
        choose("translate", "toolbar_icon_default")
        compose.runOnIdle {
            assertNull(config.iconOverrides[ToolbarAction.TRANSLATE.id])
            assertEquals("mic", config.iconOverrides[ToolbarAction.CLIPBOARD.id])
            assertEquals("more_horiz", config.iconOverrides[CUSTOMIZE_TOOLBAR_ICON_KEY])
            assertEquals(Icons.Rounded.MoreHoriz, toolbarIconFor(config.iconOverrides[CUSTOMIZE_TOOLBAR_ICON_KEY]))
            state = state.copy(panel = KeyboardPanel.KEYS)
        }
        compose.onNodeWithContentDescription("Clipboard").performClick()
        compose.runOnIdle { assertEquals(KeyboardPanel.CLIPBOARD, state.panel) }
    }

    @Test fun iconSelectionsPersistInBackupAndPreserveOtherSettings() = runBlocking {
        assertTrue(toolbarIconChoices.size >= 100)
        assertEquals(toolbarIconChoices.size, toolbarIconChoices.map { it.id }.distinct().size)
        assertNull(toolbarIconFor("unknown"))
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        settings.importSettingsJson(JSONArray(), JSONObject())
        val original = settings.toolbarVisibilityFlow.first()
        settings.updateToolbarVisibility {
            ToolbarAction.entries.filterNot { action -> action.isQuickInputTool }.fold(it) { config, action ->
                config.withIcon(action.id, if (action == ToolbarAction.CLIPBOARD) "more_horiz" else "grid")
            }.withIcon(CUSTOMIZE_TOOLBAR_ICON_KEY, "bot:bot_chat")
        }
        val saved = SettingsRepository(context).toolbarVisibilityFlow.first()
        assertEquals("more_horiz", saved.iconOverrides[ToolbarAction.CLIPBOARD.id])
        assertEquals("bot:bot_chat", saved.iconOverrides[CUSTOMIZE_TOOLBAR_ICON_KEY])
        assertEquals(original.order, saved.order)
        assertEquals(original.hiddenActions, saved.hiddenActions)
        assertEquals(ToolbarAction.entries.count { !it.isQuickInputTool } + 1, saved.iconOverrides.size)
        val backup = settings.exportSettingsJson(JSONObject())
        settings.updateToolbarVisibility { it.copy(iconOverrides = emptyMap()) }
        settings.importSettingsJson(backup)
        assertEquals(saved.iconOverrides, SettingsRepository(context).toolbarVisibilityFlow.first().iconOverrides)
    }
}
