package com.example.ime

import android.os.SystemClock
import android.view.KeyEvent
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import com.example.data.model.QuickInputTool

internal fun InputConnection.moveTextEditCursor(tool: QuickInputTool, selecting: Boolean): Boolean {
    val code = when (tool) {
        QuickInputTool.CURSOR_LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
        QuickInputTool.CURSOR_RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
        QuickInputTool.CURSOR_UP -> KeyEvent.KEYCODE_DPAD_UP
        QuickInputTool.CURSOR_DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
        QuickInputTool.LINE_START -> KeyEvent.KEYCODE_MOVE_HOME
        QuickInputTool.LINE_END -> KeyEvent.KEYCODE_MOVE_END
        else -> return false
    }
    if (!selecting && when (tool) {
            QuickInputTool.CURSOR_UP, QuickInputTool.LINE_START -> moveToSelectionEdge(towardEnd = false)
            QuickInputTool.CURSOR_DOWN, QuickInputTool.LINE_END -> moveToSelectionEdge(towardEnd = true)
            else -> false
        }) return true

    val now = SystemClock.uptimeMillis()
    val modifiers = if (selecting) KeyEvent.META_SHIFT_ON else 0
    val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
    for (action in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
        sendKeyEvent(KeyEvent(now, now, action, code, 0, modifiers,
            android.view.KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
    }
    return true
}

// A DPAD key the editor does not consume can move focus to another view.
private fun InputConnection.moveToSelectionEdge(towardEnd: Boolean): Boolean {
    val snapshot = getExtractedText(ExtractedTextRequest(), 0) ?: return false
    val length = snapshot.text?.length ?: return false
    val start = snapshot.selectionStart
    val end = snapshot.selectionEnd
    val offset = snapshot.startOffset
    if (offset < 0 || start !in 0..length || end !in 0..length) return false
    if (start != end) {
        val cursor = offset + if (towardEnd) maxOf(start, end) else minOf(start, end)
        setSelection(cursor, cursor)
        return true
    }
    if (offset != 0 || snapshot.partialStartOffset >= 0 || snapshot.partialEndOffset >= 0) return false
    // At the document edge, the editor may have nowhere left to move.
    return end == if (towardEnd) length else 0
}

internal enum class TextSelectionAction { SELECT_ALL, CLEAR, TOGGLE_ALL }

internal fun InputConnection.updateTextSelection(action: TextSelectionAction, finishComposition: Boolean) {
    // End the composition and move the selection in one editor transaction, without
    // sending synthetic keys or requesting another input window.
    beginBatchEdit()
    try {
        if (finishComposition) finishComposingText()
        val extracted = getExtractedText(ExtractedTextRequest(), 0)
        val length = extracted?.text?.length
        val offset = extracted?.startOffset ?: -1
        val start = extracted?.selectionStart ?: -1
        val end = extracted?.selectionEnd ?: -1
        val complete = extracted != null && offset == 0 && length != null &&
            extracted.partialStartOffset < 0 && extracted.partialEndOffset < 0
        val allSelected = complete && minOf(start, end) == 0 && maxOf(start, end) == length

        if (action == TextSelectionAction.CLEAR || (action == TextSelectionAction.TOGGLE_ALL && allSelected)) {
            if (offset >= 0 && length != null && start in 0..length && end in 0..length && start != end) {
                val cursor = offset + if (action == TextSelectionAction.CLEAR) maxOf(start, end) else end
                setSelection(cursor, cursor)
            }
            return
        }

        if (complete && length != null) {
            if (action == TextSelectionAction.TOGGLE_ALL && length == 0) return
            val applied = setSelection(0, length)
            if (applied || action == TextSelectionAction.SELECT_ALL) return
        }
        // Some editors expose only partial text. Ask the editor to select all first.
        if (!performContextMenuAction(android.R.id.selectAll) &&
            action == TextSelectionAction.SELECT_ALL && length != null
        ) {
            val windowStart = offset.coerceAtLeast(0)
            setSelection(windowStart, windowStart + length)
        }
    } finally {
        endBatchEdit()
    }
}
