package com.example.ime

import android.content.Context
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.ExtractedText
import android.view.inputmethod.ExtractedTextRequest
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.QuickInputTool
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TextEditInputTest {
    private class Editor : BaseInputConnection(View(ApplicationProvider.getApplicationContext<Context>()), true) {
        var snapshot: ExtractedText? = ExtractedText().apply {
            text = "عربي English"
            partialStartOffset = -1
            partialEndOffset = -1
        }
        val keyEvents = mutableListOf<KeyEvent>()
        val menu = mutableListOf<Int>()
        val calls = mutableListOf<String>()
        override fun beginBatchEdit(): Boolean = calls.add("begin")
        override fun endBatchEdit(): Boolean = calls.add("end")
        override fun finishComposingText(): Boolean = calls.add("finish composing")
        override fun getExtractedText(request: ExtractedTextRequest?, flags: Int) = snapshot
        override fun sendKeyEvent(event: KeyEvent): Boolean = keyEvents.add(event)
        override fun performContextMenuAction(id: Int): Boolean = menu.add(id)
        override fun setSelection(start: Int, end: Int): Boolean {
            calls.add("selection $start..$end")
            snapshot?.selectionStart = start
            snapshot?.selectionEnd = end
            return true
        }
    }

    @Test fun physicalArrowsAndLineKeysExtendSelectionOnlyInSelectMode() {
        val editor = Editor()
        assertTrue(editor.moveTextEditCursor(QuickInputTool.CURSOR_LEFT, true))
        assertTrue(editor.moveTextEditCursor(QuickInputTool.LINE_END, false))
        assertFalse(editor.moveTextEditCursor(QuickInputTool.PASTE, false))
        assertEquals(listOf(KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_MOVE_END, KeyEvent.KEYCODE_MOVE_END), editor.keyEvents.map { it.keyCode })
        assertEquals(listOf(true, true, false, false), editor.keyEvents.map { it.isShiftPressed })
        assertEquals(listOf(0, 1, 0, 1), editor.keyEvents.map { it.action })
    }

    @Test fun selectAllTogglesAndRespectsEditorsWithoutExtractedText() {
        val editor = Editor()
        val snapshot = editor.snapshot!!
        editor.updateTextSelection(TextSelectionAction.TOGGLE_ALL, finishComposition = false)
        assertEquals(0, snapshot.selectionStart)
        assertEquals(snapshot.text.length, snapshot.selectionEnd)
        editor.updateTextSelection(TextSelectionAction.TOGGLE_ALL, finishComposition = false)
        assertEquals(snapshot.text.length, snapshot.selectionStart)
        assertEquals(snapshot.selectionStart, snapshot.selectionEnd)
        editor.snapshot = null
        editor.updateTextSelection(TextSelectionAction.TOGGLE_ALL, finishComposition = false)
        assertEquals(listOf(android.R.id.selectAll), editor.menu)
    }

    @Test fun downAndEndAfterSelectAllCollapseWithoutSendingFocusNavigation() {
        for (tool in listOf(QuickInputTool.CURSOR_DOWN, QuickInputTool.LINE_END)) {
            val editor = Editor()
            val snapshot = editor.snapshot!!.apply { text = "أول سطر\nLast line" }
            editor.updateTextSelection(TextSelectionAction.TOGGLE_ALL, finishComposition = false)
            assertTrue(editor.moveTextEditCursor(tool, selecting = false))
            assertEquals(snapshot.text.length, snapshot.selectionStart)
            assertEquals(snapshot.selectionStart, snapshot.selectionEnd)
            assertTrue(editor.moveTextEditCursor(tool, selecting = false))
            assertTrue(editor.keyEvents.isEmpty())
        }
    }

    @Test fun quickSelectThenClearFinishesCompositionBeforeSelectingAndOnlyMovesCursorToClear() {
        val editor = Editor()
        val end = editor.snapshot!!.text.length
        editor.updateTextSelection(TextSelectionAction.SELECT_ALL, finishComposition = true)
        editor.updateTextSelection(TextSelectionAction.CLEAR, finishComposition = false)
        assertEquals(listOf("begin", "finish composing", "selection 0..$end", "end",
            "begin", "selection $end..$end", "end"), editor.calls)
        assertTrue(editor.menu.isEmpty())
        assertTrue(editor.keyEvents.isEmpty())
    }

    @Test fun clearUsesAbsoluteEndOfReversedSelectionInPartialWindow() {
        val editor = Editor()
        editor.snapshot!!.apply {
            startOffset = 40
            selectionStart = 8
            selectionEnd = 2
        }
        editor.updateTextSelection(TextSelectionAction.CLEAR, finishComposition = false)
        assertEquals(listOf("begin", "selection 48..48", "end"), editor.calls)
    }
}
