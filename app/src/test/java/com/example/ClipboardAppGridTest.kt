package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import org.robolectric.RobolectricTestRunner
import com.example.data.local.ClipboardEntity
import com.example.ui.screens.ClipboardDictionaryScreen
import com.example.ui.screens.ClipboardGridCenter
import com.example.ui.screens.clipboardDropIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w480dp-h1000dp")
class ClipboardAppGridTest {
    @get:Rule val compose = createComposeRule()

    @Composable
    private fun Screen(clips: List<ClipboardEntity>, initialDialog: String? = null,
                       onPin: (ClipboardEntity) -> Unit = {}, onDelete: (Long) -> Unit = {},
                       onMove: (ClipboardEntity, Int) -> Unit = { _, _ -> }) {
        ClipboardDictionaryScreen(isAr = false, clipboardItems = clips, learnedWords = emptyList(),
            onAddManualClip = { _, _ -> }, onTogglePinClip = onPin, onDeleteClip = onDelete,
            onMovePinnedClipTo = onMove, onClearUnpinned = {}, onAddCustomWord = { _, _ -> },
            onDeleteLearnedWord = { _, _ -> }, onResetDictionary = {}, initialDialog = initialDialog)
    }

    @Test fun pinnedCardsUseStaggeredColumnsAndKeepActions() {
        val clips = listOf(
            ClipboardEntity(id = 1, text = "Short", isPinned = true),
            ClipboardEntity(id = 2, text = "Long first line\nSecond line\nThird line\nFourth line\nFifth line", isPinned = true),
            ClipboardEntity(id = 3, text = "Third", isPinned = true)
        )
        var copied: androidx.compose.ui.platform.ClipboardManager? = null
        var pinnedId: Long? = null
        var deletedId: Long? = null
        compose.setContent {
            copied = LocalClipboardManager.current
            MaterialTheme { Box(Modifier.fillMaxSize()) { Screen(clips, onPin = { pinnedId = it.id }, onDelete = { deletedId = it }) } }
        }
        val grid = compose.onNodeWithTag("app_clipboard_grid")
        grid.performScrollToNode(hasTestTag("app_clipboard_pinned_3"))
        val first = compose.onNodeWithTag("app_clipboard_pinned_1").fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithTag("app_clipboard_pinned_2").fetchSemanticsNode().boundsInRoot
        val third = compose.onNodeWithTag("app_clipboard_pinned_3").fetchSemanticsNode().boundsInRoot
        assertEquals(first.top, second.top, 1f)
        assertTrue("First two cards should occupy separate columns", first.right <= second.left || second.right <= first.left)
        assertTrue("Longer text should make its card taller: short=$first long=$second next=$third", second.height > first.height)
        assertTrue("The next card should fill the shorter column: short=$first long=$second next=$third", third.top < second.bottom)
        fun action(label: String, id: Int) = compose.onNode(hasContentDescription(label) and hasAnyAncestor(hasTestTag("app_clipboard_pinned_$id")), useUnmergedTree = true)
        action("Expand text", 2).performClick()
        action("Collapse text", 2).assertExists()
        action("Copy", 1).performClick()
        compose.runOnIdle { assertEquals("Short", copied?.getText()?.text) }
        action("Unpin", 1).performClick()
        action("Delete", 1).performClick()
        compose.runOnIdle { assertEquals(1L, pinnedId); assertEquals(1L, deletedId) }
        compose.onNode(hasText("Shortcut") and hasAnyAncestor(hasTestTag("app_clipboard_pinned_1")), useUnmergedTree = true).assertExists()
    }

    @Test fun draggingCardsMovesToTargetPosition() {
        val clips = listOf(
            ClipboardEntity(id = 11, text = "needle one", isPinned = true),
            ClipboardEntity(id = 12, text = "hidden entry", isPinned = true),
            ClipboardEntity(id = 13, text = "needle three", isPinned = true)
        )
        var move: Pair<Long, Int>? = null
        compose.setContent { MaterialTheme { Screen(clips, onMove = { clip, index -> move = clip.id to index }) } }
        val grid = compose.onNodeWithTag("app_clipboard_grid")
        grid.performScrollToNode(hasTestTag("app_clipboard_pinned_12"))
        val source = compose.onNodeWithTag("app_clipboard_pinned_11").fetchSemanticsNode().boundsInRoot
        val target = compose.onNodeWithTag("app_clipboard_pinned_12").fetchSemanticsNode().boundsInRoot
        val delta = target.center - source.center
        compose.onNodeWithTag("app_clipboard_pinned_11").performTouchInput {
            down(center)
            advanceEventTime(700)
            moveBy(Offset(delta.x / 2, delta.y / 2))
            moveBy(Offset(delta.x / 2, delta.y / 2))
            up()
        }
        compose.runOnIdle { assertEquals(11L to 1, move) }
    }

    @Test fun filteredDropUsesTheOriginalPinnedIndex() {
        val visible = listOf(ClipboardGridCenter(11, 50f, 100f), ClipboardGridCenter(13, 250f, 100f))
        assertEquals(2, clipboardDropIndex(11, 200f, 0f, visible, listOf(11, 12, 13)))
        assertEquals(0, clipboardDropIndex(11, 0f, 0f, visible, listOf(11, 12, 13)))
        assertEquals(null, clipboardDropIndex(12, 0f, 0f, visible, listOf(11, 12, 13)))
    }
}
