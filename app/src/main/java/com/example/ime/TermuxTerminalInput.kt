package com.example.ime

import android.os.SystemClock
import android.text.InputType
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

internal fun EditorInfo?.isTermuxTerminal(): Boolean {
    if (this?.packageName != "com.termux") return false
    // TerminalView advertises either TYPE_NULL or this classless type in character input mode.
    // Termux also has ordinary text fields, which must retain normal composition.
    return inputType == InputType.TYPE_NULL ||
        inputType == (InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)
}

internal class TermuxTerminalInput private constructor(private val connection: InputConnection) {
    // TerminalView drains committed text to the PTY; composing text is only buffered.
    fun commit(text: String) = connection.commitText(text, 1)

    fun backspace() = sendKey(KeyEvent.KEYCODE_DEL)

    fun enter() = sendKey(KeyEvent.KEYCODE_ENTER)

    private fun sendKey(code: Int) {
        val now = SystemClock.uptimeMillis()
        val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        for (action in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
            connection.sendKeyEvent(KeyEvent(now, now, action, code, 0, 0,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
        }
    }

    companion object {
        fun forEditor(info: EditorInfo?, connection: InputConnection): TermuxTerminalInput? =
            if (info.isTermuxTerminal()) TermuxTerminalInput(connection) else null
    }
}
