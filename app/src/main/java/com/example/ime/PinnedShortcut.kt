package com.example.ime

import android.text.InputType
import android.view.inputmethod.InputConnection
import com.example.data.local.ClipboardEntity

internal fun shortcutExpansion(
    word: String,
    items: List<ClipboardEntity>,
    inputType: Int,
    incognito: Boolean
): String? {
    val inputClass = inputType and InputType.TYPE_MASK_CLASS
    val variation = inputType and InputType.TYPE_MASK_VARIATION
    if (incognito || inputClass != InputType.TYPE_CLASS_TEXT ||
        variation in setOf(InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)
    ) return null
    if (word.isEmpty()) return null
    return items.filter { it.isPinned && it.shortcut.isNotEmpty() && it.shortcut == word }
        .singleOrNull()?.text
}

internal fun InputConnection.commitShortcutExpansion(expansion: String, boundary: String): Boolean {
    beginBatchEdit()
    return try {
        if (!setComposingText(expansion, 1)) false
        else {
            finishComposingText()
            commitText(boundary, 1)
            true
        }
    } finally {
        endBatchEdit()
    }
}
