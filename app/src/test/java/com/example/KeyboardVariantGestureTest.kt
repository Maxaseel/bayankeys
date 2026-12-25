package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.example.data.model.KeyboardLanguage
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.ime.BayanKeyboardView
import com.example.ime.KeyboardUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KeyboardVariantGestureTest {
    @get:Rule val compose = createComposeRule()

    @Test fun shortSwipeAcrossLettersDoesNotTapTheStartingKey() {
        var typed = ""
        var glide = ""
        var allowed by androidx.compose.runtime.mutableStateOf(true)
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(activeLanguage = KeyboardLanguage.ENGLISH),
                    themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    clipboardItems = emptyList(), onKeyText = { typed += it }, onGlideWord = { glide = it },
                    glideAllowed = allowed,
                    onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {}, onSwitchLanguage = {},
                    onEnter = {}, onSuggestionClick = {}, onProofreadClick = {}, onTranslateClick = {},
                    onUndoAiClick = {}, onSelectTranslateTarget = {}, onPanelChange = {},
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        val origin = compose.onRoot().fetchSemanticsNode().boundsInRoot.topLeft
        val keys = listOf("h", "e", "l", "o").map {
            compose.onNodeWithTag("keyboard_variant_key_$it").fetchSemanticsNode().boundsInRoot.center - origin
        }
        compose.onRoot().performTouchInput {
            down(keys[0])
            keys.drop(1).forEach { moveTo(it, delayMillis = 35) }
            up()
        }
        compose.runOnIdle {
            assertEquals("", typed)
            assertEquals("helo", glide)
            glide = ""
            allowed = false
        }
        compose.onRoot().performTouchInput {
            down(keys[0])
            keys.drop(1).forEach { moveTo(it, delayMillis = 35) }
            up()
        }
        compose.runOnIdle { assertEquals("", glide) }
    }

    private fun keyboard(language: KeyboardLanguage, onText: (String) -> Unit) {
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(activeLanguage = language), themeConfig = KeyboardThemeConfig(),
                    sizeConfig = KeyboardSizeConfig(), clipboardItems = emptyList(), onKeyText = onText,
                    onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {}, onSwitchLanguage = {},
                    onEnter = {}, onSuggestionClick = {}, onProofreadClick = {}, onTranslateClick = {},
                    onUndoAiClick = {}, onSelectTranslateTarget = {}, onPanelChange = {},
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
    }

    @Test fun latinVariantsMoveFromTheHeldKeyAndReleaseOrCancelSafely() {
        var text = ""
        keyboard(KeyboardLanguage.ENGLISH) { text += it }
        val key = compose.onNodeWithTag("keyboard_variant_key_a")
        val node = key.fetchSemanticsNode()
        val rootWidth = compose.onRoot().fetchSemanticsNode().size.width.toFloat()
        val left = 1f - node.positionInRoot.x
        val right = rootWidth - 2f - node.positionInRoot.x
        key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
        key.performTouchInput { moveTo(Offset(right, center.y)) }
        compose.onNodeWithTag("keyboard_variant_option_7").assertIsSelected()
        compose.runOnIdle { assertEquals("", text) }
        key.performTouchInput { up() }
        compose.onNodeWithTag("keyboard_variant_popup").assertDoesNotExist()
        compose.runOnIdle { assertEquals("ā", text); text = "" }

        key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
        key.performTouchInput { moveTo(Offset(left, center.y)) }
        compose.onNodeWithTag("keyboard_variant_option_0").assertIsSelected()
        key.performTouchInput { up() }
        compose.runOnIdle { assertEquals("à", text); text = "" }

        key.performTouchInput { down(center); advanceEventTime(800); up() }
        compose.onNodeWithTag("keyboard_variant_popup").assertDoesNotExist()
        compose.runOnIdle { assertEquals("", text) }
        key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
        key.performTouchInput { moveTo(Offset(right, center.y)); cancel() }
        compose.onNodeWithTag("keyboard_variant_popup").assertDoesNotExist()
        compose.runOnIdle { assertEquals("", text) }
        key.performTouchInput { down(center); up() }
        compose.runOnIdle { assertEquals("a", text) }
    }

    @Test fun arabicLetterListScrollsAndCanReachBothEndsFromAnEdgeKey() {
        var text = ""
        keyboard(KeyboardLanguage.ARABIC) { text += it }
        val key = compose.onNodeWithTag("keyboard_variant_key_ض")
        val node = key.fetchSemanticsNode()
        val rootWidth = compose.onRoot().fetchSemanticsNode().size.width.toFloat()
        val left = 1f - node.positionInRoot.x
        val right = rootWidth - 2f - node.positionInRoot.x
        key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
        key.performTouchInput { moveTo(Offset(right, center.y)) }
        compose.onNodeWithTag("keyboard_variant_option_8").assertIsSelected()
        key.performTouchInput { moveTo(Offset(left, center.y)) }
        compose.onNodeWithTag("keyboard_variant_option_0").assertIsSelected()
        key.performTouchInput { moveTo(Offset(right, center.y)) }
        compose.onNodeWithTag("keyboard_variant_option_8").assertIsSelected()
        key.performTouchInput { up() }
        compose.onNodeWithTag("keyboard_variant_popup").assertDoesNotExist()
        compose.runOnIdle { assertEquals("ـ", text) }
    }
    @Test fun keyWithOneAlternativeAlsoInsertsOnHorizontalRelease() {
        var text = ""
        keyboard(KeyboardLanguage.ENGLISH) { text += it }
        val key = compose.onNodeWithTag("keyboard_variant_key_z")
        key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
        key.performTouchInput { moveBy(Offset(40f * compose.density.density, 0f)) }
        compose.onNodeWithTag("keyboard_variant_option_0").assertIsSelected()
        key.performTouchInput { up() }
        compose.onNodeWithTag("keyboard_variant_popup").assertDoesNotExist()
        compose.runOnIdle { assertEquals("ž", text) }
    }

    @Test fun verticalSlideOnArabicYehSelectsItsHintWithoutHorizontalTravel() {
        var text = ""
        keyboard(KeyboardLanguage.ARABIC) { text += it }
        val key = compose.onNodeWithTag("keyboard_variant_key_ي")
        val density = compose.density.density
        for (direction in listOf(1, -1)) {
            key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
            key.performTouchInput { moveBy(Offset(3f * density, direction * 18f * density)) }
            compose.onNodeWithTag("keyboard_variant_option_0").assertIsSelected()
            compose.runOnIdle { assertEquals("", text) }
            key.performTouchInput { up() }
            compose.onNodeWithTag("keyboard_variant_popup").assertDoesNotExist()
            compose.runOnIdle { assertEquals("ئ", text); text = "" }
        }
        key.performTouchInput { down(center); up() }
        compose.runOnIdle { assertEquals("ي", text) }
    }

    @Test fun periodKeyKeepsItsExistingGridAndVerticalSelection() {
        var text = ""
        keyboard(KeyboardLanguage.ARABIC) { text += it }
        val key = compose.onNodeWithTag("keyboard_variant_key_.")
        val density = compose.density.density
        key.performTouchInput { down(center); advanceEventTime(800); moveBy(Offset(0f, -1f)) }
        compose.onNodeWithTag("keyboard_period_popup").assertExists()
        compose.onNodeWithTag("keyboard_variant_popup").assertDoesNotExist()
        // Third item in the first row of the unchanged 5-column grid.
        key.performTouchInput { moveTo(Offset(center.x, -95f * density)) }
        compose.onNodeWithTag("keyboard_period_option_2").assertIsSelected()
        key.performTouchInput { up() }
        compose.onNodeWithTag("keyboard_period_popup").assertDoesNotExist()
        compose.runOnIdle { assertEquals("ْ", text) }
    }
}
