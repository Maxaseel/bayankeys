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
    private val source: Node,
    private val fromFocusedEditor: Boolean = false,
    private val original: String = text,
    private val selection: IntRange = text.indices
) {
    val boundsInScreen: Rect = Rect().also(source::getBoundsInScreen)
    val canApply: Boolean get() = fromFocusedEditor && source.writable()

    fun isCurrentSource(root: Node): Boolean = currentSource(root) != null

    private fun currentSource(root: Node): Node? {
        if (root.windowId != windowId || root.packageName?.toString() != packageName) return null
        val current = if (fromFocusedEditor) root.focusedEditor() else source.takeIf { it.refresh() }
        if (current == null || current != source || current.windowId != windowId ||
            current.packageName?.toString() != packageName || current.hasPrivateAncestor() ||
            current.availableText() != original
        ) return null
        if (fromFocusedEditor &&
            bubbleSelection(original, current.textSelectionStart, current.textSelectionEnd) != selection
        ) return null
        return current
    }

    fun applyTo(root: Node, result: String): Boolean = applyWithUndo(root, result) != null

    fun applyWithUndo(root: Node, result: String): ((Node) -> Boolean)? {
        if (!canApply) return null
        val focus = currentSource(root)?.takeIf { it.writable() } ?: return null
        val current = focus.availableText() ?: return null
        val updated = bubbleReplacement(
            original, current, selection,
            bubbleSelection(current, focus.textSelectionStart, focus.textSelectionEnd), result
        ) ?: return null
        if (updated.length > MAX_BUBBLE_TEXT || !focus.setBubbleText(updated)) return null
        return { activeRoot ->
            val active = if (activeRoot.windowId == windowId &&
                activeRoot.packageName?.toString() == packageName
            ) activeRoot.focusedEditor() else null
            active != null && active == source && active.writable() && !active.hasPrivateAncestor() &&
                active.availableText() == updated && active.setBubbleText(original)
        }
    }
}

private fun Node.setBubbleText(value: String): Boolean = performAction(Node.ACTION_SET_TEXT, Bundle().apply {
    putCharSequence(Node.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
})

internal fun Node.hasFocusedBubbleEditor(): Boolean = focusedEditor() != null

internal fun Node.captureEditor(): BubbleCapture? = focusedEditor()?.captureNode()

private fun Node.focusedEditor(): Node? {
    val direct = findFocus(Node.FOCUS_INPUT)
    if (direct != null && (direct.packageName != packageName || direct.hasPrivateAncestor())) return null
    if (direct?.isEditable == true && direct.isFocused) return direct

    // Some virtual hierarchies report a focused container. Only accept a descendant that
    // independently reports input focus and editability, and never cross a protected branch.
    val pending = ArrayDeque<Node>()
    pending.addLast(direct ?: this)
    var visited = 0
    while (pending.isNotEmpty() && visited++ < 700) {
        val node = pending.removeLast()
        if (node.packageName != packageName) continue
        if (node.privateNode()) continue
        if (node.isFocused && node.isEditable && node.isVisibleToUser) return node
        for (i in 0 until minOf(node.childCount, (700 - visited - pending.size).coerceAtLeast(0))) {
            node.getChild(i)?.let(pending::addLast)
        }
    }
    return null
}

internal enum class BubbleDragMode { EDITOR, LENS, BLOCKED }

internal fun Node.dragModeAt(x: Int, y: Int): BubbleDragMode {
    var editorHit = false
    val allowed = visitBubbleTarget(x, y) { node, _ ->
        if (node.isFocused && node.isEditable && node.isVisibleToUser) editorHit = true
    }
    return when {
        !allowed -> BubbleDragMode.BLOCKED
        editorHit -> BubbleDragMode.EDITOR
        else -> BubbleDragMode.LENS
    }
}

internal fun Node.captureAt(x: Int, y: Int): BubbleCapture? {
    val candidates = mutableListOf<Pair<Node, Long>>()
    if (!visitBubbleTarget(x, y) { node, area -> candidates += node to area }) return null
    // Decide whether the entire hit is protected before reading any text, including container text.
    val ordered = candidates.sortedBy { it.second }
    val editor = ordered.firstOrNull { (node, _) -> node.isFocused && node.isEditable && node.isVisibleToUser }
    if (editor != null) return editor.first.captureNode()
    return ordered.firstNotNullOfOrNull { (node, _) -> node.captureNode() }
}

private fun Node.visitBubbleTarget(x: Int, y: Int, candidate: (Node, Long) -> Unit): Boolean {
    var visited = 0
    var blocked = false
    val bounds = Rect()
    fun visit(node: Node, depth: Int) {
        if (++visited > 700 || depth > 50) {
            blocked = true
            return
        }
        if (node.packageName != packageName) return
        node.getBoundsInScreen(bounds)
        if (!bounds.contains(x, y)) return
        if (node.privateNode()) {
            blocked = true
            return
        }
        val area = bounds.width().toLong() * bounds.height()
        for (i in 0 until node.childCount) {
            if (blocked) return
            node.getChild(i)?.let { visit(it, depth + 1) }
        }
        if (!blocked) candidate(node, area)
    }
    visit(this, 0)
    return !blocked
}

private fun Node.captureNode(): BubbleCapture? {
    val value = availableText()?.takeIf(String::isNotBlank) ?: return null
    val pkg = packageName?.toString() ?: return null
    return if (isEditable && isFocused) {
        val selection = bubbleSelection(value, textSelectionStart, textSelectionEnd)
        val selected = value.substring(selection).takeIf(String::isNotBlank) ?: return null
        BubbleCapture(windowId, pkg, selected, this, true, value, selection)
    } else {
        BubbleCapture(windowId, pkg, value, this)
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
