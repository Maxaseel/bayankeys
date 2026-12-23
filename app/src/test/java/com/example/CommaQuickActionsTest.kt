package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CommaQuickActionsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun holdingThenSlidingHorizontallySelectsAndReleaseDismisses() {
        var selected: KeyboardPanel? = null
        var text = ""
        var action = ""
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(), themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    clipboardItems = emptyList(),
                    onKeyText = { text += it }, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = { action = "language" }, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {},
                    onPanelChange = { selected = it }, onClipboardPaste = {}, onClipboardPinToggle = {},
                    onClipboardDelete = {}, onOpenSettings = { action = "settings" },
                    onQuickToolClick = { action = "one-handed" }
                )
            }
        }
        val key = compose.onNodeWithTag("keyboard_comma_quick_actions")
        key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
        fun centerX(label: String) = compose.onNodeWithTag("comma_action_$label").fetchSemanticsNode().let {
            it.positionOnScreen.x + it.size.width / 2f
        }
        val step = centerX("الحافظة") - centerX("الإيموجي")
        key.performTouchInput { moveBy(Offset(step, 0f)) }
        compose.onNodeWithTag("comma_action_الحافظة").assertIsSelected()
        compose.onNodeWithTag("comma_action_الإيموجي").assertIsNotSelected()
        compose.runOnIdle { assertEquals(null, selected) }
        key.performTouchInput { up() }
        compose.onNodeWithTag("comma_action_الحافظة").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(KeyboardPanel.CLIPBOARD, selected)
            assertEquals("", text)
            selected = null
        }
        key.performTouchInput { down(center); advanceEventTime(800); up() }
        compose.onNodeWithTag("comma_action_الإيموجي").assertDoesNotExist()
        compose.runOnIdle { assertEquals(null, selected); assertEquals("", text) }
        for ((steps, expected) in listOf(2 to "language", -1 to "one-handed", -2 to "settings")) {
            compose.runOnIdle { action = "" }
            key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
            key.performTouchInput { moveBy(Offset(step * steps, 0f)); up() }
            compose.onNodeWithTag("comma_action_الإيموجي").assertDoesNotExist()
            compose.runOnIdle { assertEquals(expected, action) }
        }
    }
    @Test fun draggingAcrossOptionsChangesHighlightAndLeavingCancels() {
        var selected: KeyboardPanel? = null
        var typed = ""
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(), themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    clipboardItems = emptyList(), onKeyText = { typed += it }, onBackspace = {}, onShiftToggle = {},
                    onSymbolsToggle = {}, onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {},
                    onProofreadClick = {}, onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {},
                    onPanelChange = { selected = it }, onClipboardPaste = {}, onClipboardPinToggle = {},
                    onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        val key = compose.onNodeWithTag("keyboard_comma_quick_actions")
        key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
        fun centerOf(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().let {
            it.positionOnScreen.x + it.size.width / 2f
        }
        val step = centerOf("comma_action_الحافظة") - centerOf("comma_action_الإيموجي")
        key.performTouchInput { moveBy(Offset(step, 0f)) }
        compose.onNodeWithTag("comma_action_الحافظة").assertIsSelected()
        key.performTouchInput { moveBy(Offset(-step, 0f)) }
        compose.onNodeWithTag("comma_action_الحافظة").assertIsNotSelected()
        compose.onNodeWithTag("comma_action_الإيموجي").assertIsSelected()
        key.performTouchInput { moveBy(Offset(0f, -150f)); up() }
        compose.runOnIdle { assertEquals(null, selected); assertEquals("", typed) }
        compose.onNodeWithTag("comma_action_الإيموجي").assertDoesNotExist()
        key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
        key.performTouchInput { moveBy(Offset(step, 0f)) }
        compose.onNodeWithTag("comma_action_الحافظة").assertIsSelected()
        key.performTouchInput { cancel() }
        compose.onNodeWithTag("comma_action_الحافظة").assertDoesNotExist()
        compose.runOnIdle { assertEquals(null, selected); assertEquals("", typed) }
    }

}
