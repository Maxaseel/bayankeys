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
    val now = SystemClock.uptimeMillis()
    val modifiers = if (selecting) KeyEvent.META_SHIFT_ON else 0
    val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
    for (action in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
        sendKeyEvent(KeyEvent(now, now, action, code, 0, modifiers,
            android.view.KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
    }
    return true
}

internal fun InputConnection.toggleTextEditSelectAll() {
    val snapshot = getExtractedText(ExtractedTextRequest(), 0)
    val length = snapshot?.text?.length
    if (snapshot != null && length != null && snapshot.startOffset == 0 &&
        snapshot.partialStartOffset < 0 && snapshot.partialEndOffset < 0
    ) {
        if (length == 0) return
        val allSelected = minOf(snapshot.selectionStart, snapshot.selectionEnd) == 0 &&
            maxOf(snapshot.selectionStart, snapshot.selectionEnd) == length
        val applied = if (allSelected) setSelection(snapshot.selectionEnd, snapshot.selectionEnd)
            else setSelection(0, length)
        if (applied || allSelected) return
    }
    performContextMenuAction(android.R.id.selectAll)
}
