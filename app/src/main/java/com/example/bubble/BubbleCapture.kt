package com.example.bubble

import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.accessibility.AccessibilityNodeInfo as Node

/** Holds only the explicitly requested source. Never write a capture to disk or app history. */
internal class BubbleCapture(
    val windowId: Int,
    val packageName: String,
    val text: String,
    private val editor: Node? = null,
    private val original: String = text,
    private val selection: IntRange = text.indices
) {
    val canApply: Boolean get() = editor != null

    fun applyTo(root: Node, result: String): Boolean {
        if (editor == null || root.windowId != windowId || root.packageName?.toString() != packageName) return false
        val focus = root.findFocus(Node.FOCUS_INPUT) ?: return false
        if (focus != editor || focus.packageName?.toString() != packageName || !focus.writable() || focus.hasPrivateAncestor()) return false
        val current = focus.availableText() ?: return false
        val updated = bubbleReplacement(
            original, current, selection,
            bubbleSelection(current, focus.textSelectionStart, focus.textSelectionEnd), result
        ) ?: return false
        return focus.performAction(Node.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(Node.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, updated)
        })
    }
}

internal fun Node.captureEditor(): BubbleCapture? {
    val focus = findFocus(Node.FOCUS_INPUT) ?: return null
    if (!focus.isEditable || focus.packageName != packageName || focus.hasPrivateAncestor()) return null
    return focus.captureNode()
}

internal fun Node.captureAt(x: Int, y: Int): BubbleCapture? {
    var visited = 0
    var best: BubbleCapture? = null
    var smallest = Long.MAX_VALUE
    val bounds = Rect()

    fun visit(node: Node, depth: Int) {
        if (++visited > 700 || depth > 50 || node.packageName != packageName || node.privateNode()) return
        node.getBoundsInScreen(bounds)
        if (!bounds.contains(x, y)) return
        val area = bounds.width().toLong() * bounds.height()
        if (area <= smallest) {
            node.captureNode()?.let {
                smallest = area
                best = it
            }
        }
        for (i in 0 until node.childCount) {
            if (visited >= 700) break
            node.getChild(i)?.let { visit(it, depth + 1) }
        }
    }

    visit(this, 0)
    return best
}

private fun Node.captureNode(): BubbleCapture? {
    val value = availableText()?.takeIf(String::isNotBlank) ?: return null
    val pkg = packageName?.toString() ?: return null
    return if (writable() && isFocused) {
        val selection = bubbleSelection(value, textSelectionStart, textSelectionEnd)
        val selected = value.substring(selection).takeIf(String::isNotBlank) ?: return null
        BubbleCapture(windowId, pkg, selected, this, value, selection)
    } else {
        BubbleCapture(windowId, pkg, value)
    }
}

private fun Node.writable(): Boolean =
    isEditable && isEnabled && isVisibleToUser && actionList.any { it.id == Node.ACTION_SET_TEXT }

private fun Node.availableText(): String? {
    if (!isVisibleToUser || (Build.VERSION.SDK_INT >= 26 && isShowingHintText)) return null
    val value = text ?: return null
    return value.takeIf { it.length in 1..MAX_BUBBLE_TEXT }?.toString()
}

private fun Node.hasPrivateAncestor(): Boolean {
    var node: Node? = this
    repeat(50) {
        val current = node ?: return false
        if (current.privateNode()) return true
        node = current.parent
    }
    return node != null
}

private fun Node.privateNode(): Boolean {
    if (isPassword || (Build.VERSION.SDK_INT >= 34 && isAccessibilityDataSensitive)) return true
    val variation = inputType and InputType.TYPE_MASK_VARIATION
    return when (inputType and InputType.TYPE_MASK_CLASS) {
        InputType.TYPE_CLASS_TEXT -> variation in setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        )
        InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        else -> false
    }
}
