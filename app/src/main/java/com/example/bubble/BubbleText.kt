package com.example.bubble

import android.graphics.Rect
import kotlin.math.roundToInt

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

internal fun bubbleLensPreviewTop(
    lensY: Float, lensRadius: Float, fingerY: Float, chipHeight: Float, viewHeight: Float,
    gap: Float, fingerClearance: Float
): Float {
    val lastTop = (viewHeight - chipHeight).coerceAtLeast(0f)
    val above = minOf(lensY - lensRadius - gap, fingerY - fingerClearance) - chipHeight
    val below = maxOf(lensY + lensRadius + gap, fingerY + fingerClearance)
    val canPlaceAbove = above in 0f..lastTop
    val canPlaceBelow = below in 0f..lastTop
    return when {
        canPlaceAbove && (fingerY >= lensY || !canPlaceBelow) -> above
        canPlaceBelow -> below
        fingerY >= viewHeight / 2 -> 0f
        else -> lastTop
    }
}

internal fun fitBubbleSize(requestedPx: Int, screen: Rect): Int =
    minOf(requestedPx, screen.width(), screen.height()).coerceAtLeast(1)

internal fun bubbleLabelSize(sizeDp: Float): Float = (16f * sizeDp / BubblePreferences.defaultSize).coerceIn(14f, 34f)

internal fun bubbleDockY(frame: Rect, size: Int, fraction: Float): Int {
    val safeFraction = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else .44f
    return frame.top + ((frame.height() - size).coerceAtLeast(0) * safeFraction).roundToInt()
}

internal fun bubbleFrameAboveKeyboard(frame: Rect, keyboard: Rect?): Rect = Rect(frame).apply {
    if (keyboard != null && keyboard.top in (top + 1) until bottom &&
        keyboard.bottom >= bottom && keyboard.left <= left && keyboard.right >= right
    ) bottom = keyboard.top
}


internal data class BubbleSnap(val startX: Int, val targetX: Int, val y: Int, val right: Boolean)

internal fun bubbleSnap(frame: Rect, width: Int, height: Int, centerX: Int, centerY: Int): BubbleSnap {
    val left = frame.left
    val right = (frame.right - width).coerceAtLeast(left)
    val startX = (centerX - width / 2).coerceIn(left, right)
    val y = (centerY - height / 2).coerceIn(frame.top, (frame.bottom - height).coerceAtLeast(frame.top))
    val toRight = right - startX <= startX - left
    return BubbleSnap(startX, if (toRight) right else left, y, toRight)
}
