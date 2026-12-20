package com.example.ime

import android.icu.text.BreakIterator
import android.view.inputmethod.InputConnection
import java.util.Locale

internal fun previousGraphemeStart(text: String): Int {
    if (text.isEmpty()) return 0
    val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
    iterator.setText(text)
    return iterator.preceding(text.length).takeIf { it != BreakIterator.DONE } ?: 0
}

internal fun InputConnection.deletePreviousGrapheme() {
    val before = getTextBeforeCursor(1024, 0)?.toString()
    if (before.isNullOrEmpty() || (before.length == 1 && Character.isLowSurrogate(before[0]))) {
        if (!deleteSurroundingTextInCodePoints(1, 0)) deleteSurroundingText(1, 0)
        return
    }
    deleteSurroundingText(before.length - previousGraphemeStart(before), 0)
}
