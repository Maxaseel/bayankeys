package com.example

import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.platform.LocalConfiguration
import com.example.data.model.BotGroupItem
import com.example.data.model.CustomBotItem
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.ToolbarAction
import com.example.data.model.ToolbarVisibilityConfig
import com.example.data.model.visibleKeyboardBots
import com.example.ime.BayanKeyboardView
import com.example.ime.KeyboardPanel
import com.example.ime.KeyboardUiState
import com.example.ime.moveBotGroupInToolbar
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
class BotKeyboardScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun visibleGroupShortcutAppearsWithoutScrollingInArabicToolbar() {
        val groups = listOf(BotGroupItem(id = 7, name = "كتابة"))
        val bots = (1L..3L).map { CustomBotItem(id = it, name = "بوت $it", prompt = "نص") }
        var separateQuickTools by mutableStateOf(false)
        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag("ar")) }
            CompositionLocalProvider(LocalConfiguration provides configuration) {
                MaterialTheme {
                    BayanKeyboardView(
                        state = KeyboardUiState(), themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(quickToolsSecondRow = separateQuickTools),
                        toolbarConfig = ToolbarVisibilityConfig(order = ToolbarAction.defaultOrder() + ToolbarAction.TOOL_COPY), clipboardItems = emptyList(),
                        customBots = bots, botGroups = groups,
                        onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                        onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                        onTranslateClick = {}, onSelectTranslateTarget = {}, onUndoAiClick = {}, onPanelChange = {},
                        onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                    )
                }
            }
        }
        compose.onNodeWithTag("keyboard_bot_group_7").assertIsDisplayed()
        compose.onNode(
            hasTestTag("keyboard_bot_group_7") and hasAnyAncestor(hasTestTag("keyboard_primary_toolbar")),
            useUnmergedTree = true
        ).assertIsDisplayed()
        compose.onNodeWithTag("keyboard_bot_groups_row").assertDoesNotExist()
        compose.onNodeWithContentDescription("Customize Toolbar Icons & Number Row").assertIsDisplayed()
        compose.runOnIdle { separateQuickTools = true }
        compose.onNodeWithTag("keyboard_quick_tools_row").assertIsDisplayed()
        compose.onNode(
            hasTestTag("keyboard_bot_group_7") and hasAnyAncestor(hasTestTag("keyboard_primary_toolbar")),
            useUnmergedTree = true
        ).assertIsDisplayed()
    }

    @Test
    fun groupShortcutsRunOnlyVisibleBotsAndUpdateLive() {
        val groups = mutableStateListOf(BotGroupItem(id = 1, name = "Writing"), BotGroupItem(id = 2, name = "Editing"))
        val bots = mutableStateListOf(
            CustomBotItem(id = 1, name = "Writer", prompt = "Write", groupId = 1, isPinnedToToolbar = false),
            CustomBotItem(id = 2, name = "Editor", prompt = "Edit", groupId = 2, isPinnedToToolbar = false)
        )
        var state by mutableStateOf(KeyboardUiState())
        var invoked = 0L
        var manageCount = 0
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = state, themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    toolbarConfig = ToolbarVisibilityConfig(order = listOf(ToolbarAction.BOTS)),
                    clipboardItems = emptyList(), customBots = visibleKeyboardBots(bots, groups),
                    botGroups = groups.filter { it.isVisible }, isPreviewMode = true,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onRunCustomBot = { invoked = it.id }, onOpenBotsManager = { manageCount++ }, onTranslateClick = {}, onSelectTranslateTarget = {},
                    onUndoAiClick = {}, onPanelChange = { state = state.copy(panel = it) },
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithTag("keyboard_bot_group_1").performClick()
        compose.onNodeWithTag("keyboard_custom_bot_1").performClick()
        compose.runOnIdle { assertEquals(1L, invoked) }
        compose.onNodeWithTag("keyboard_bot_group_2").performClick()
        compose.onNodeWithTag("keyboard_custom_bot_1").assertDoesNotExist()
        compose.onNodeWithTag("keyboard_custom_bot_2").performClick()
        compose.runOnIdle { assertEquals(2L, invoked); state = state.copy(isAiBusy = true) }
        compose.onNodeWithTag("keyboard_custom_bot_2").assertIsNotEnabled()
        compose.runOnIdle { state = state.copy(isAiBusy = false); bots[1] = bots[1].copy(isVisible = false) }
        compose.onNodeWithTag("keyboard_custom_bot_2").assertDoesNotExist()
        compose.runOnIdle { bots[1] = bots[1].copy(isVisible = true) }
        compose.onNodeWithTag("keyboard_custom_bot_2").assertExists()
        compose.runOnIdle { groups[1] = groups[1].copy(isVisible = false) }
        compose.onNodeWithTag("keyboard_bot_group_2").assertDoesNotExist()
        compose.onNodeWithTag("keyboard_custom_bot_2").assertDoesNotExist()
        compose.runOnIdle { groups[1] = groups[1].copy(isVisible = true) }
        compose.onNodeWithTag("keyboard_bot_group_2").performClick()
        compose.onNodeWithTag("keyboard_custom_bot_2").assertExists()
        compose.runOnIdle { assertEquals(KeyboardPanel.BOTS, state.panel) }
        compose.runOnIdle {
            groups[0] = groups[0].copy(isVisible = false)
            groups[1] = groups[1].copy(isVisible = false)
        }
        compose.onNodeWithTag("keyboard_bot_groups_row").assertDoesNotExist()
        compose.onNodeWithTag("keyboard_manage_bots").performClick()
        compose.runOnIdle { assertEquals(1, manageCount) }
    }

    @Test
    fun longPressMovesGroupWithinThePrimaryToolbar() {
        val groups = listOf(BotGroupItem(id = 1, name = "Writing"), BotGroupItem(id = 2, name = "Editing"))
        val bot = CustomBotItem(id = 3, name = "Bot", prompt = "Prompt")
        var order by mutableStateOf(emptyList<String>())
        var state by mutableStateOf(KeyboardUiState())
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = state, themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    toolbarConfig = ToolbarVisibilityConfig(order = listOf(ToolbarAction.BOTS)), botToolbarOrder = order,
                    clipboardItems = emptyList(), customBots = listOf(bot), botGroups = groups, isPreviewMode = true,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onSelectTranslateTarget = {}, onUndoAiClick = {},
                    onPanelChange = { state = state.copy(panel = it) },
                    onMoveBotGroup = { id, current, target -> order = moveBotGroupInToolbar(order, current, id, target) },
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithTag("keyboard_bot_group_1").performTouchInput {
            down(center)
            advanceEventTime(800)
            moveBy(Offset(250f, 0f))
            up()
        }
        compose.runOnIdle {
            assertTrue("Group should move past the other group", order.indexOf("group:1") > order.indexOf("group:2"))
            assertEquals(KeyboardPanel.KEYS, state.panel)
        }
    }
}
