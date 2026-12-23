package com.example.ime

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.moveDecorationStyle
import com.example.data.model.normalizeDecorationOrder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DecorationOrderTest {
    @get:Rule val compose = createComposeRule()

    @Test fun closeButtonStaysOnRightInBothLanguages() {
        var isArabic by mutableStateOf(true)
        var closed = 0
        compose.setContent {
            MaterialTheme {
                ArabicDecorationPanel(
                    styles = listOf("None", "First"), selectedIndex = 0, order = listOf(1),
                    onMove = { _, _ -> }, palette = KeyboardThemeConfig().resolvePalette(false),
                    height = 350.dp, isArabicUi = isArabic, decorationEnabled = true,
                    onToggleDecorationEnabled = {}, onSelect = {}, onClose = { closed++ }
                )
            }
        }
        for (arabic in listOf(true, false)) {
            compose.runOnIdle { isArabic = arabic }
            val title = compose.onNodeWithText(if (arabic) "زخرفة الكتابة" else "Text decoration").fetchSemanticsNode().boundsInRoot
            val close = compose.onNodeWithContentDescription(if (arabic) "إغلاق" else "Close").fetchSemanticsNode().boundsInRoot
            assertTrue("Close should be right of title", close.left >= title.right)
            compose.onNodeWithContentDescription(if (arabic) "إغلاق" else "Close").performClick()
        }
        compose.runOnIdle { assertEquals(2, closed) }
    }

    @Test fun orderNormalizesOldOrInvalidDataAndMovesToAnyPosition() {
        val order = normalizeDecorationOrder(listOf(3, 3, -1, 8, 1, 0), 5)
        assertEquals(listOf(3, 1, 2, 4), order)
        assertEquals(listOf(4, 3, 1, 2), moveDecorationStyle(order, 4, 1))
        assertEquals(listOf(1, 2, 4, 3), moveDecorationStyle(order, 3, 4))
        assertEquals(order, moveDecorationStyle(order, 0, 1))
        assertEquals(order, moveDecorationStyle(order, 3, 0))
    }

    @Test fun movedOrderSurvivesReopenBackupAndProfileWithoutChangingSelectionOrPause() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        val original = settings.exportSettingsJson(JSONObject())
        try {
            settings.selectDecorationStyle(41)
            settings.setDecorationEnabled(false)
            settings.moveDecorationStyle(41, 1)
            val reopened = SettingsRepository(context)
            assertEquals(41, reopened.decorationOrderFlow.first().first())
            assertEquals(41, reopened.decorationStyleIndexFlow.first())
            assertFalse(reopened.decorationEnabledFlow.first())
            val backup = settings.exportSettingsJson(JSONObject())
            settings.saveKeyboardProfile("decoration ordering")
            settings.moveDecorationStyle(41, 41)
            assertEquals(41, reopened.decorationOrderFlow.first().last())
            settings.applyKeyboardProfile("decoration ordering")
            assertEquals(41, reopened.decorationOrderFlow.first().first())
            settings.moveDecorationStyle(41, 20)
            settings.importSettingsJson(backup)
            assertEquals(41, reopened.decorationOrderFlow.first().first())
            assertEquals(41, reopened.decorationStyleIndexFlow.first())
            assertFalse(reopened.decorationEnabledFlow.first())
        } finally {
            settings.importSettingsJson(original, replace = true)
        }
    }

    @Test fun choosePositionInPanelKeepsSelectedStyleAndUpdatesNumber() {
        var order by mutableStateOf(listOf(1, 2, 3))
        var selected by mutableStateOf(3)
        compose.setContent {
            MaterialTheme {
                ArabicDecorationPanel(
                    styles = listOf("No decoration", "1- first", "2- second", "3- third"),
                    selectedIndex = selected, order = order,
                    onMove = { id, position -> order = moveDecorationStyle(order, id, position) },
                    palette = KeyboardThemeConfig().resolvePalette(false), height = 400.dp, isArabicUi = false,
                    decorationEnabled = false, onToggleDecorationEnabled = {}, onSelect = { selected = it }, onClose = {}
                )
            }
        }
        compose.onNodeWithTag("decoration_move_3").performClick()
        compose.onNodeWithTag("decoration_position_1").performClick()
        compose.runOnIdle { assertEquals(listOf(3, 1, 2), order); assertEquals(3, selected) }
        compose.onNodeWithText("1- third").assertExists()
        compose.onNodeWithText("Style 1 saved — paused").assertExists()
        compose.onNodeWithText("2- first").performClick()
        compose.runOnIdle { assertEquals(1, selected) }
    }
    @Test fun longPressDragMovesStyleAndDoesNotChangeSelection() {
        var order by mutableStateOf(listOf(1, 2, 3))
        var selected by mutableStateOf(0)
        compose.setContent {
            MaterialTheme {
                ArabicDecorationPanel(
                    styles = listOf("No decoration", "1- first", "2- second", "3- third"),
                    selectedIndex = selected, order = order,
                    onMove = { id, position -> order = moveDecorationStyle(order, id, position) },
                    palette = KeyboardThemeConfig().resolvePalette(false), height = 450.dp, isArabicUi = false,
                    decorationEnabled = true, onToggleDecorationEnabled = {}, onSelect = { selected = it }, onClose = {}
                )
            }
        }
        compose.onNodeWithTag("decoration_item_1").performTouchInput {
            down(center)
            advanceEventTime(800)
            moveBy(Offset(0f, height * 2.1f))
            up()
        }
        compose.runOnIdle { assertEquals(listOf(2, 3, 1), order); assertEquals(0, selected) }
        compose.onNodeWithText("3- first").assertExists()
    }

    @Test fun draggingAtEdgeScrollsToMoreDistantStyles() {
        var order by mutableStateOf((1..30).toList())
        compose.setContent {
            MaterialTheme {
                ArabicDecorationPanel(
                    styles = listOf("No decoration") + (1..30).map { "$it- style $it" },
                    selectedIndex = 0, order = order,
                    onMove = { id, position -> order = moveDecorationStyle(order, id, position) },
                    palette = KeyboardThemeConfig().resolvePalette(false), height = 350.dp, isArabicUi = false,
                    decorationEnabled = true, onToggleDecorationEnabled = {}, onSelect = {}, onClose = {}
                )
            }
        }
        val area = compose.onNodeWithTag("decoration_drag_area")
        val areaBounds = area.fetchSemanticsNode().boundsInRoot
        val itemBounds = compose.onNodeWithTag("decoration_item_1").fetchSemanticsNode().boundsInRoot
        val start = itemBounds.center - areaBounds.topLeft
        area.performTouchInput {
            down(start)
            advanceEventTime(800)
            moveTo(Offset(start.x, areaBounds.height - 3f))
        }
        compose.mainClock.advanceTimeBy(1800)
        area.performTouchInput { up() }
        compose.runOnIdle { org.junit.Assert.assertTrue("Style should move beyond the initially visible items: $order", order.indexOf(1) > 4) }
    }

    @Test fun normalSwipeStillScrollsWithoutReordering() {
        var order by mutableStateOf((1..30).toList())
        compose.setContent {
            MaterialTheme {
                ArabicDecorationPanel(
                    styles = listOf("No decoration") + (1..30).map { "$it- style $it" },
                    selectedIndex = 0, order = order,
                    onMove = { id, position -> order = moveDecorationStyle(order, id, position) },
                    palette = KeyboardThemeConfig().resolvePalette(false), height = 350.dp, isArabicUi = false,
                    decorationEnabled = true, onToggleDecorationEnabled = {}, onSelect = {}, onClose = {}
                )
            }
        }
        compose.onNodeWithTag("decoration_drag_area").performTouchInput { swipeUp() }
        compose.onNodeWithTag("decoration_item_8").assertExists()
        compose.runOnIdle { assertEquals((1..30).toList(), order) }
    }

}
