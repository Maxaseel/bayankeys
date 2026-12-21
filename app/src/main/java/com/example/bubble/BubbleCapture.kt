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
    private val selection: IntRange = text.indices,
    private val descriptionSource: Boolean = false,
    internal val ocrBounds: Rect? = null
) {
    val boundsInScreen: Rect = ocrBounds?.let(::Rect) ?: Rect().also(source::getBoundsInScreen)
    val canApply: Boolean get() = fromFocusedEditor && source.writable()

    fun isCurrentSource(root: Node): Boolean = currentSource(root) != null

    private fun currentSource(root: Node): Node? {
        if (root.windowId != windowId || root.packageName?.toString() != packageName) return null
        if (ocrBounds != null) return root.takeIf { it.canOcrBubbleArea(ocrBounds) }
        val current = if (fromFocusedEditor) root.focusedEditor() else source.takeIf { it.refresh() }
        if (current == null || current != source || current.windowId != windowId ||
            current.packageName?.toString() != packageName || current.hasPrivateAncestor() ||
            current.availableText(allowDescription = descriptionSource) != original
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

internal sealed interface BubbleHit {
    data class Text(val capture: BubbleCapture) : BubbleHit
    data object Empty : BubbleHit
    data object Blocked : BubbleHit
}

internal fun Node.captureAt(x: Int, y: Int): BubbleCapture? =
    (bubbleHitAt(x, y) as? BubbleHit.Text)?.capture

internal fun Node.bubbleHitAt(x: Int, y: Int): BubbleHit {
    val candidates = mutableListOf<Pair<Node, Long>>()
    if (!visitBubbleTarget(x, y) { node, area -> candidates += node to area }) return BubbleHit.Blocked
    val ordered = candidates.sortedBy { it.second }
    val editor = ordered.firstOrNull { (node, _) -> node.isFocused && node.isEditable && node.isVisibleToUser }
    val capture = if (editor != null) editor.first.captureNode()
        else ordered.firstNotNullOfOrNull { (node, _) -> node.captureNode(allowDescription = true) }
    return if (capture == null) BubbleHit.Empty else BubbleHit.Text(capture)
}

private fun Node.visitBubbleTarget(x: Int, y: Int, candidate: (Node, Long) -> Unit): Boolean =
    walkBubbleBounds({ bounds -> bounds.contains(x, y) }, candidate = candidate)

internal fun Node.canOcrBubbleArea(area: Rect): Boolean =
    !area.isEmpty && walkBubbleBounds({ bounds -> Rect.intersects(bounds, area) }, strict = true) { _, _ -> }

private fun Node.walkBubbleBounds(matches: (Rect) -> Boolean, strict: Boolean = false, candidate: (Node, Long) -> Unit): Boolean {
    var visited = 0
    var blocked = false
    val bounds = Rect()
    fun visit(node: Node, depth: Int) {
        if (++visited > 1200 || depth > 60) {
            blocked = true
            return
        }
        node.getBoundsInScreen(bounds)
        val hit = matches(bounds)
        if (!hit && !bounds.isEmpty && depth != 0) return
        if (node.packageName != packageName) {
            if (strict || hit) blocked = true
            return
        }
        if (node.privateNode()) {
            blocked = true
            return
        }
        val area = bounds.width().toLong() * bounds.height()
        for (i in 0 until node.childCount) {
            if (blocked) return
            val child = node.getChild(i)
            if (child != null) visit(child, depth + 1)
            else if (strict) { blocked = true; return }
        }
        if (!blocked && hit) candidate(node, area)
    }
    visit(this, 0)
    return !blocked
}

internal fun Node.ocrBubbleCapture(area: Rect, recognized: String): BubbleCapture? {
    val pkg = packageName?.toString() ?: return null
    if (recognized.length !in 1..MAX_BUBBLE_TEXT || recognized.isBlank()) return null
    return BubbleCapture(windowId, pkg, recognized, this, ocrBounds = Rect(area))
}

private fun Node.captureNode(allowDescription: Boolean = false): BubbleCapture? {
    val literalText = availableText()
    val fromDescription = allowDescription && !isEditable && literalText.isNullOrBlank()
    val value = availableText(allowDescription = fromDescription)?.takeIf(String::isNotBlank) ?: return null
    val pkg = packageName?.toString() ?: return null
    return if (isEditable && isFocused) {
        val selection = bubbleSelection(value, textSelectionStart, textSelectionEnd)
        val selected = value.substring(selection).takeIf(String::isNotBlank) ?: return null
        BubbleCapture(windowId, pkg, selected, this, true, value, selection)
    } else {
        BubbleCapture(windowId, pkg, value, this, descriptionSource = fromDescription)
    }
}

private fun Node.writable(): Boolean =
    isEditable && isEnabled && isVisibleToUser && actionList.any { it.id == Node.ACTION_SET_TEXT }

private fun Node.availableText(allowDescription: Boolean = false): String? {
    if (!isVisibleToUser || (Build.VERSION.SDK_INT >= 26 && isShowingHintText)) return null
    val value = if (allowDescription && !isEditable && text.isNullOrBlank()) contentDescription else text
    value ?: return null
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
