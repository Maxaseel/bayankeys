package com.example.ime

import android.os.SystemClock
import android.text.InputType
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.InputConnection

// Restricted editors may accept key events even when they reject a text commit.
// Resolve the whole credential first so an unsupported character never causes a partial fallback.
internal fun InputConnection.insertCredential(
    value: String,
    keyEventsOnly: Boolean,
    keyEvents: (CharArray) -> Array<KeyEvent>? = { KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents(it) }
): Boolean {
    if (value.isEmpty()) return false
    finishComposingText()
    if (!keyEventsOnly && commitText(value, 1)) return true
    if (value.any(Char::isISOControl)) return false
    val events = keyEvents(value.toCharArray())?.takeIf { it.isNotEmpty() } ?: return false
    return events.all { sendKeyEvent(KeyEvent.changeTimeRepeat(it, SystemClock.uptimeMillis(), 0)) }
}

internal const val SENSITIVE_CLIP_KEY = "android.content.extra.IS_SENSITIVE"
internal const val BUBBLE_CLIP_KEY = "com.example.bayankeys.BUBBLE_CLIP"

internal fun isCredentialEditor(inputType: Int?): Boolean {
    val type = inputType ?: return false
    val variation = type and InputType.TYPE_MASK_VARIATION
    return when (type and InputType.TYPE_MASK_CLASS) {
        InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        else -> false
    }
}
