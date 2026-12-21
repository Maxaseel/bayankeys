package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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

    @Test fun holdAndSlideToClipboardThenTapAnotherOption() {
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
        val keyNode = key.fetchSemanticsNode()
        val actionNode = compose.onNodeWithTag("comma_action_الحافظة").fetchSemanticsNode()
        val start = keyNode.positionOnScreen + Offset(keyNode.size.width / 2f, keyNode.size.height / 2f)
        val end = actionNode.positionOnScreen + Offset(actionNode.size.width / 2f, actionNode.size.height / 2f)
        key.performTouchInput { moveBy(Offset(end.x - start.x, end.y - start.y)) }
        compose.onNodeWithTag("comma_action_الحافظة").assertIsSelected()
        compose.onNodeWithTag("comma_action_الإيموجي").assertIsNotSelected()
        compose.runOnIdle { assertEquals(null, selected) }
        key.performTouchInput { up() }
        compose.runOnIdle {
            assertEquals("start=$start end=$end", KeyboardPanel.CLIPBOARD, selected)
            assertEquals("", text)
            selected = null
        }
        key.performTouchInput { down(center); advanceEventTime(800); up() }
        compose.onNodeWithTag("comma_action_الإيموجي").performClick()
        compose.runOnIdle { assertEquals(KeyboardPanel.EMOJI, selected) }
        for ((label, expected) in listOf("تبديل اللغة" to "language", "وضع اليد الواحدة" to "one-handed", "الإعدادات" to "settings")) {
            compose.runOnIdle { action = "" }
            key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
            val keyNode = key.fetchSemanticsNode()
            val actionNode = compose.onNodeWithTag("comma_action_$label").fetchSemanticsNode()
            val start = keyNode.positionOnScreen + Offset(keyNode.size.width / 2f, keyNode.size.height / 2f)
            val end = actionNode.positionOnScreen + Offset(actionNode.size.width / 2f, actionNode.size.height / 2f)
            key.performTouchInput { moveBy(end - start); up() }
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
        val anchor = key.fetchSemanticsNode().let { it.positionOnScreen + Offset(it.size.width / 2f, it.size.height / 2f) }
        fun centerOf(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().let {
            it.positionOnScreen + Offset(it.size.width / 2f, it.size.height / 2f)
        }
        val clipboard = centerOf("comma_action_الحافظة")
        val emoji = centerOf("comma_action_الإيموجي")
        key.performTouchInput { moveBy(clipboard - anchor) }
        compose.onNodeWithTag("comma_action_الحافظة").assertIsSelected()
        key.performTouchInput { moveBy(emoji - clipboard) }
        compose.onNodeWithTag("comma_action_الحافظة").assertIsNotSelected()
        compose.onNodeWithTag("comma_action_الإيموجي").assertIsSelected()
        key.performTouchInput { moveBy(Offset(0f, -150f)); up() }
        compose.runOnIdle { assertEquals(null, selected); assertEquals("", typed) }
        compose.onNodeWithTag("comma_action_الإيموجي").assertDoesNotExist()
    }

}
