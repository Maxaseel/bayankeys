package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.QuickInputTool
import com.example.data.model.ToolbarAction
import com.example.data.model.ToolbarVisibilityConfig
import com.example.ime.BayanKeyboardView
import com.example.ime.KeyboardPanel
import com.example.ime.KeyboardUiState
import com.example.ime.moveToolbarEntry
import com.example.ime.toolbarActionsAfterMove
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuickToolsToolbarTest {
    @get:Rule val compose = createComposeRule()

    @Test fun gearOpensInKeyboardSettingsWithNotesAndThemes() {
        var panel by mutableStateOf(KeyboardPanel.KEYS)
        var size by mutableStateOf(KeyboardSizeConfig())
        var opened: com.example.ime.KeyboardDestination? = null
        var inserted = ""
        var preset = ""
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.ENGLISH) }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MaterialTheme {
                    BayanKeyboardView(
                        state = KeyboardUiState(panel = panel), themeConfig = KeyboardThemeConfig(), sizeConfig = size,
                        toolbarConfig = ToolbarVisibilityConfig(order = listOf(ToolbarAction.SETTINGS)),
                        clipboardItems = emptyList(), isPreviewMode = true,
                        onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                        onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                        onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {},
                        onPanelChange = { panel = it }, onClipboardPaste = { inserted = it; panel = KeyboardPanel.KEYS },
                        onClipboardPinToggle = {}, onClipboardDelete = {},
                        onOpenSettings = { error("The gear must open inside the keyboard") },
                        notes = listOf(com.example.data.local.NoteEntity(title = "Meeting", content = "Review the agenda", folderId = 1)),
                        noteFolders = listOf(com.example.data.local.NoteFolderEntity(id = 1, name = "Work"),
                            com.example.data.local.NoteFolderEntity(id = 2, name = "Study")),
                        onOpenKeyboardDestination = { opened = it },
                        onApplyKeyboardPreset = { preset = it.id },
                        onUpdateSizeConfig = { size = it(size) }
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Keyboard Settings").performClick()
        compose.onNodeWithText("Vibration").performClick()
        compose.runOnIdle { assertFalse(size.hapticFeedback) }
        compose.onNodeWithTag("keyboard_settings_shortcuts").performScrollToNode(hasText("Notes"))
        compose.onNodeWithText("Notes").performClick()
        compose.onNodeWithText("Study").performClick()
        compose.onNodeWithText("Meeting").assertDoesNotExist()
        compose.onNodeWithText("Work").performClick()
        compose.onNodeWithContentDescription("New note").performClick()
        compose.runOnIdle { assertEquals(com.example.ime.KeyboardDestination.NEW_NOTE, opened) }
        compose.onNodeWithContentDescription("Open notes in Bayan").performClick()
        compose.runOnIdle { assertEquals(com.example.ime.KeyboardDestination.NOTES, opened) }
        compose.onNodeWithText("Meeting").performClick()
        compose.runOnIdle { assertEquals("Review the agenda", inserted) }
        compose.onNodeWithContentDescription("Keyboard Settings").performClick()
        compose.onNodeWithTag("keyboard_settings_shortcuts").performScrollToNode(hasText("Themes"))
        compose.onNodeWithText("Themes").performClick()
        compose.onNodeWithText("Deep Black").performClick()
        compose.runOnIdle { assertEquals("deep_black", preset) }
    }

    @Test fun separateRowCanBeCollapsedExpandedDraggedAndUsed() {
        var size by mutableStateOf(KeyboardSizeConfig(quickToolsSecondRow = true))
        var toolbar by mutableStateOf(ToolbarVisibilityConfig(order = listOf(ToolbarAction.CLIPBOARD, ToolbarAction.TOOL_COPY, ToolbarAction.TOOL_PASTE)))
        var panel by mutableStateOf(KeyboardPanel.KEYS)
        var order by mutableStateOf(emptyList<String>())
        var invoked: QuickInputTool? = null
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.ENGLISH) }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MaterialTheme {
                    BayanKeyboardView(
                        state = KeyboardUiState(panel = panel), themeConfig = KeyboardThemeConfig(), sizeConfig = size,
                        toolbarConfig = toolbar, botToolbarOrder = order, clipboardItems = emptyList(), isPreviewMode = true,
                        onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                        onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                        onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {},
                        onPanelChange = { panel = it }, onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {},
                        onOpenSettings = {}, onQuickToolClick = { invoked = it }, onUpdateSizeConfig = { size = it(size) },
                        onMoveToolbarEntry = { key, visible, target, isAr ->
                            order = moveToolbarEntry(order, visible, key, target)
                            toolbar = toolbar.copy(order = toolbarActionsAfterMove(toolbar.order, order.filter { it in visible }, isAr))
                        }
                    )
                }
            }
        }
        val main = compose.onNodeWithTag("keyboard_primary_toolbar").fetchSemanticsNode().boundsInRoot
        val line = compose.onNodeWithTag("quick_tools_separator").fetchSemanticsNode().boundsInRoot
        val row = compose.onNodeWithTag("keyboard_quick_tools_row").fetchSemanticsNode().boundsInRoot
        assertTrue(main.bottom <= line.top)
        assertTrue(line.bottom <= row.top)
        compose.onNodeWithTag("keyboard_toolbar_entry_action:quick_copy").assertDoesNotExist()
        compose.onNodeWithContentDescription("Collapse quick input tools").performClick()
        compose.onNodeWithTag("keyboard_quick_tools_row").assertDoesNotExist()
        compose.runOnIdle { assertFalse(size.quickToolsExpanded); panel = KeyboardPanel.TEXT_EDIT }
        compose.runOnIdle { panel = KeyboardPanel.KEYS }
        compose.onNodeWithContentDescription("Expand quick input tools").performClick()
        compose.onNodeWithTag("keyboard_quick_tools_row").assertExists()

        val from = compose.onNodeWithTag("keyboard_quick_tool_quick_copy").fetchSemanticsNode().boundsInRoot.center
        val to = compose.onNodeWithTag("keyboard_quick_tool_quick_paste").fetchSemanticsNode().boundsInRoot.center
        compose.onNodeWithTag("keyboard_quick_tool_quick_copy").performTouchInput {
            down(center); advanceEventTime(800); moveBy(Offset(to.x - from.x + 10f, to.y - from.y)); up()
        }
        compose.runOnIdle {
            assertEquals(null, invoked)
            assertTrue(toolbar.order.indexOf(ToolbarAction.TOOL_COPY) > toolbar.order.indexOf(ToolbarAction.TOOL_PASTE))
        }
        compose.onNodeWithContentDescription("Copy").performClick()
        compose.runOnIdle { assertEquals(QuickInputTool.COPY, invoked) }
        compose.runOnIdle { size = size.copy(quickToolsSecondRow = false) }
        compose.onNodeWithTag("keyboard_quick_tools_row").assertDoesNotExist()
        compose.onNodeWithTag("quick_tools_separator").assertDoesNotExist()
        compose.onNodeWithTag("keyboard_toolbar_entry_action:quick_copy").assertExists()
        compose.onNodeWithContentDescription("Collapse quick input tools").performClick()
        compose.onNodeWithTag("keyboard_toolbar_entry_action:quick_copy").assertDoesNotExist()
        compose.onNodeWithContentDescription("Expand quick input tools").performClick()
        compose.onNodeWithTag("keyboard_toolbar_entry_action:quick_copy").assertExists()
    }

    @Test fun collapsedStatePersistsInSettingsAndBackup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        settings.importSettingsJson(JSONArray(), JSONObject())
        assertTrue(settings.sizeConfigFlow.first().quickToolsExpanded)
        settings.updateSizeConfig { it.copy(quickToolsExpanded = false) }
        assertFalse(SettingsRepository(context).sizeConfigFlow.first().quickToolsExpanded)
        val backup = settings.exportSettingsJson(JSONObject())
        settings.updateSizeConfig { it.copy(quickToolsExpanded = true) }
        settings.importSettingsJson(backup)
        assertFalse(SettingsRepository(context).sizeConfigFlow.first().quickToolsExpanded)
    }

    @Test fun glideTypingSettingPersistsAndRestoresFromSettingsBackup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        val original = settings.sizeConfigFlow.first().glideTyping
        try {
            settings.updateSizeConfig { it.copy(glideTyping = false) }
            assertFalse(SettingsRepository(context).sizeConfigFlow.first().glideTyping)
            val backup = settings.exportSettingsJson(JSONObject())
            settings.updateSizeConfig { it.copy(glideTyping = true) }
            assertTrue(SettingsRepository(context).sizeConfigFlow.first().glideTyping)
            settings.importSettingsJson(backup)
            assertFalse(SettingsRepository(context).sizeConfigFlow.first().glideTyping)
        } finally {
            settings.updateSizeConfig { it.copy(glideTyping = original) }
        }
    }

    @Test fun arabicSecondRowDragPreservesPhysicalAndSavedOrder() {
        var toolbar by mutableStateOf(ToolbarVisibilityConfig(order = listOf(ToolbarAction.CLIPBOARD, ToolbarAction.TOOL_COPY, ToolbarAction.TOOL_PASTE)))
        var order by mutableStateOf(emptyList<String>())
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag("ar")) }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MaterialTheme {
                    BayanKeyboardView(
                        state = KeyboardUiState(), themeConfig = KeyboardThemeConfig(),
                        sizeConfig = KeyboardSizeConfig(quickToolsSecondRow = true), toolbarConfig = toolbar,
                        botToolbarOrder = order, clipboardItems = emptyList(), isPreviewMode = true,
                        onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                        onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                        onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {}, onPanelChange = {},
                        onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {},
                        onMoveToolbarEntry = { key, visible, target, isAr ->
                            assertTrue(isAr)
                            order = moveToolbarEntry(order, visible, key, target)
                            toolbar = toolbar.copy(order = toolbarActionsAfterMove(toolbar.order, order.filter { it in visible }, isAr))
                        }
                    )
                }
            }
        }
        val from = compose.onNodeWithTag("keyboard_quick_tool_quick_copy").fetchSemanticsNode().boundsInRoot.center
        val to = compose.onNodeWithTag("keyboard_quick_tool_quick_paste").fetchSemanticsNode().boundsInRoot.center
        compose.onNodeWithTag("keyboard_quick_tool_quick_copy").performTouchInput {
            down(center); advanceEventTime(800); moveBy(Offset(to.x - from.x - 10f, 0f)); up()
        }
        compose.runOnIdle { assertTrue(toolbar.order.indexOf(ToolbarAction.TOOL_COPY) > toolbar.order.indexOf(ToolbarAction.TOOL_PASTE)) }
    }
}
