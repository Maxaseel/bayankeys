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
        override fun getExtractedText(request: ExtractedTextRequest?, flags: Int) = snapshot
        override fun sendKeyEvent(event: KeyEvent): Boolean = keyEvents.add(event)
        override fun performContextMenuAction(id: Int): Boolean = menu.add(id)
        override fun setSelection(start: Int, end: Int): Boolean {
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
        editor.toggleTextEditSelectAll()
        assertEquals(0, snapshot.selectionStart)
        assertEquals(snapshot.text.length, snapshot.selectionEnd)
        editor.toggleTextEditSelectAll()
        assertEquals(snapshot.text.length, snapshot.selectionStart)
        assertEquals(snapshot.selectionStart, snapshot.selectionEnd)
        editor.snapshot = null
        editor.toggleTextEditSelectAll()
        assertEquals(listOf(android.R.id.selectAll), editor.menu)
    }
}
