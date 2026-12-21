package com.example.bubble

import android.graphics.Rect

internal const val MAX_BUBBLE_TEXT = 12_000

/** A missing or collapsed selection means the whole field. Offsets are UTF-16, as in Android. */
internal fun bubbleSelection(text: String, start: Int, end: Int): IntRange {
    return if (start in 0..text.length && end in 0..text.length && start != end) {
        minOf(start, end) until maxOf(start, end)
    } else text.indices
}

internal fun bubbleReplacement(
    original: String,
    current: String,
    originalSelection: IntRange,
    currentSelection: IntRange,
    result: String
): String? {
    if (original != current || originalSelection != currentSelection || result.isBlank() ||
        result.length > MAX_BUBBLE_TEXT
    ) return null
    return original.replaceRange(originalSelection.first, originalSelection.last + 1, result)
}

internal fun snapBubbleRight(centerX: Int, screen: Rect): Boolean = centerX >= screen.centerX()

internal fun fitBubbleSize(requestedPx: Int, screen: Rect): Int =
    minOf(requestedPx, screen.width(), screen.height()).coerceAtLeast(1)

internal fun bubbleLabelSize(sizeDp: Float): Float = (16f * sizeDp / BubblePreferences.defaultSize).coerceIn(14f, 34f)
