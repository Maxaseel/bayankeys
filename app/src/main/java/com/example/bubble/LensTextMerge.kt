package com.example.bubble

import android.graphics.Rect
import java.text.Normalizer
import java.util.Locale

internal fun mergeLensText(accessible: List<AccessibleText>, optical: List<AccessibleText>): List<AccessibleText> {
    fun normalized(text: String) = Normalizer.normalize(text, Normalizer.Form.NFKC)
        .lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
    fun overlaps(a: Rect, b: Rect): Boolean {
        val shared = Rect(a)
        if (!shared.intersect(b)) return false
        fun size(r: Rect) = r.width().toLong() * r.height()
        return size(shared) * 2 >= minOf(size(a), size(b))
    }
    val result = accessible.toMutableList()
    for (line in optical) {
        val value = normalized(line.text)
        if (value.isBlank()) continue
        val nearby = result.filter { overlaps(it.bounds, line.bounds) }
        fun contains(text: String, part: String) = part.isNotEmpty() && " $text ".contains(" $part ")
        if (nearby.any { contains(normalized(it.text), value) }) continue
        // A longer OCR line at the same location can complete a partial accessibility label.
        result.removeAll(nearby.filter { contains(value, normalized(it.text)) && line.bounds.contains(it.bounds.centerX(), it.bounds.centerY()) }.toSet())
        result += line
    }
    return result.sortedWith(compareBy<AccessibleText> { it.bounds.top }.thenBy { it.bounds.left })
}

internal fun opticalLine(text: String, pixels: Rect, width: Int, height: Int, area: Rect): AccessibleText? {
    if (width <= 0 || height <= 0 || text.isBlank()) return null
    val box = Rect(pixels)
    if (!box.intersect(0, 0, width, height)) return null
    return AccessibleText(text, Rect(
        area.left + (box.left.toLong() * area.width() / width).toInt(),
        area.top + (box.top.toLong() * area.height() / height).toInt(),
        area.left + ((box.right.toLong() * area.width() + width - 1) / width).toInt(),
        area.top + ((box.bottom.toLong() * area.height() + height - 1) / height).toInt()
    ))
}
