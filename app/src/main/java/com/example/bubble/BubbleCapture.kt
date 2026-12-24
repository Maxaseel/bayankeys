package com.example.bubble

import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.accessibility.AccessibilityNodeInfo as Node

/** Holds the requested source in memory; explicitly copied text may enter clipboard history. */
internal class BubbleCapture(
    val windowId: Int,
    val packageName: String,
    val text: String,
    private val source: Node?,
    private val fromFocusedEditor: Boolean = false,
    private val original: String = text,
    private val selection: IntRange = text.indices,
    private val descriptionSource: Boolean = false,
    internal val anchor: Point? = null,
    val blocks: List<AccessibleText> = emptyList()
) {
    val boundsInScreen: Rect = Rect().also { area ->
        source?.getBoundsInScreen(area) ?: blocks.forEach { area.union(it.bounds) }
    }
    val canApply: Boolean get() = fromFocusedEditor && source?.writable() == true
    val fromEditor: Boolean = source?.bubbleEditor() == true

    fun isCurrentSource(root: Node): Boolean = currentSource(root) != null

    private fun currentSource(root: Node): Node? {
        if (root.windowId != windowId || root.packageName?.toString() != packageName) return null
        val current = if (anchor != null) root.captureAt(anchor.x, anchor.y)?.source
            else if (fromFocusedEditor) root.focusedEditor() else null
        if (current == null || current != source || current.windowId != windowId ||
            current.packageName?.toString() != packageName || current.hasPrivateAncestor() ||
            current.availableText(allowDescription = descriptionSource) != original
        ) return null
        if (fromFocusedEditor &&
            bubbleSelection(original, current.textSelectionStart, current.textSelectionEnd) != selection
        ) return null
        return current
    }

    fun gradualReplacement(result: String): ((Node, String) -> ((Node) -> Boolean)?)? {
        if (!canApply || original.length - selection.count() + result.length > MAX_BUBBLE_TEXT) return null
        var expected = original
        val inserted = StringBuilder()
        fun matchingEditor(root: Node, value: String): Node? {
            if (root.windowId != windowId || root.packageName?.toString() != packageName) return null
            return root.focusedEditor()?.takeIf {
                it == source && it.writable() && !it.hasPrivateAncestor() && it.availableText() == value
            }
        }
        return step@ { root, chunk ->
            val editor = (if (inserted.isEmpty()) currentSource(root)?.takeIf { it.isFocused && it.writable() }
                else matchingEditor(root, expected)) ?: return@step null
            val updated = original.replaceRange(selection.first, selection.last + 1, inserted.append(chunk))
            if (!editor.setBubbleText(updated)) return@step null
            expected = updated
            val undo: (Node) -> Boolean = { matchingEditor(it, updated)?.setBubbleText(original) == true }
            undo
        }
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

internal fun Node.captureEditor(): BubbleCapture? = focusedEditor()?.captureNode(focused = true)

private fun Node.focusedEditor(): Node? {
    val direct = findFocus(Node.FOCUS_INPUT)
    if (direct != null && (direct.packageName != packageName || direct.windowId != windowId ||
            direct.hasPrivateAncestor())) return null
    if (direct?.bubbleEditor() == true) return direct

    // Some virtual hierarchies report a focused container. Only accept a descendant that
    // independently reports input focus and editability, and never cross a protected branch.
    val pending = ArrayDeque<Node>()
    pending.addLast(direct ?: this)
    var visited = 0
    while (pending.isNotEmpty() && visited++ < 700) {
        val node = pending.removeLast()
        if (node.packageName != packageName) continue
        if (node.privateNode()) continue
        if (node.windowId == windowId && node.isFocused && node.bubbleEditor()) return node
        for (i in 0 until minOf(node.childCount, (700 - visited - pending.size).coerceAtLeast(0))) {
            node.getChild(i)?.let(pending::addLast)
        }
    }
    return null
}

internal enum class BubbleDragMode { EDITOR, LENS, BLOCKED }

internal fun Node.dragModeAt(x: Int, y: Int): BubbleDragMode {
    var editorHit = false
    val focus by lazy { focusedEditor() }
    val allowed = visitBubbleTarget(x, y) { node, _ ->
        if (node.bubbleEditor() && (node.isFocused || node == focus)) editorHit = true
    }
    return when {
        !allowed -> BubbleDragMode.BLOCKED
        editorHit -> BubbleDragMode.EDITOR
        else -> BubbleDragMode.LENS
    }
}

internal sealed interface BubbleHit {
    data class Text(val capture: BubbleCapture, val visualBounds: Rect? = null) : BubbleHit
    data class Visual(val bounds: Rect) : BubbleHit
    data object Empty : BubbleHit
    data object Blocked : BubbleHit
}

internal fun Node.captureAt(x: Int, y: Int): BubbleCapture? =
    (bubbleHitAt(x, y) as? BubbleHit.Text)?.capture

internal fun Node.bubbleHitAt(x: Int, y: Int): BubbleHit {
    val candidates = mutableListOf<Pair<Node, Long>>()
    if (!visitBubbleTarget(x, y) { node, area -> candidates += node to area }) return BubbleHit.Blocked
    val ordered = candidates.sortedBy { it.second }
    val focus by lazy { focusedEditor() }
    val editor = ordered.firstOrNull { (node, _) -> node.bubbleEditor() && (node.isFocused || node == focus) }
    val capture = if (editor != null) editor.first.captureNode(anchor = Point(x, y), focused = true)
        else ordered.firstNotNullOfOrNull { (node, _) -> node.captureNode(allowDescription = true, anchor = Point(x, y)) }
    val visual = if (editor != null) null else ordered.firstOrNull { (node, _) ->
        node.isVisibleToUser && node.className?.toString() in setOf(
            "android.widget.ImageView", "android.widget.ImageButton", "android.view.SurfaceView",
            "android.view.TextureView", "android.widget.VideoView"
        )
    }?.first?.let { node -> Rect().also(node::getBoundsInScreen) }
    return when {
        capture != null -> BubbleHit.Text(capture, visual)
        visual != null -> BubbleHit.Visual(visual)
        else -> BubbleHit.Empty
    }
}

private fun Node.visitBubbleTarget(x: Int, y: Int, candidate: (Node, Long) -> Unit): Boolean =
    walkBubbleBounds({ bounds -> bounds.contains(x, y) }, candidate = candidate)

internal fun Node.allowsOcrIn(area: Rect): Boolean =
    walkBubbleBounds({ bounds -> Rect.intersects(bounds, area) }, rejectMissingChild = true) { _, _ -> }

internal fun Node.lensTextIn(area: Rect): List<AccessibleText> {
    val blocks = mutableListOf<AccessibleText>()
    val safe = walkBubbleBounds({ Rect.intersects(it, area) }, rejectMissingChild = true) { node, _ ->
        val bounds = Rect().also(node::getBoundsInScreen)
        if (area.contains(bounds.centerX(), bounds.centerY()) && node.childCount == 0) {
            node.readableText(descriptions = false)?.trim()?.take(MAX_BUBBLE_TEXT)
                ?.let { blocks += AccessibleText(it, bounds) }
        }
    }
    return if (safe) blocks.distinct() else emptyList()
}

private fun Node.walkBubbleBounds(
    matches: (Rect) -> Boolean, rejectMissingChild: Boolean = false, candidate: (Node, Long) -> Unit
): Boolean {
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
            if (hit) blocked = true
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
            else if (rejectMissingChild) blocked = true
        }
        if (!blocked && hit) candidate(node, area)
    }
    visit(this, 0)
    return !blocked
}

private fun Node.captureNode(
    allowDescription: Boolean = false, anchor: Point? = null, focused: Boolean = false
): BubbleCapture? {
    val literalText = availableText()
    val fromDescription = allowDescription && !isEditable && literalText.isNullOrBlank()
    val value = availableText(allowDescription = fromDescription)?.takeIf(String::isNotBlank) ?: return null
    val pkg = packageName?.toString() ?: return null
    return if (focused) {
        val selection = bubbleSelection(value, textSelectionStart, textSelectionEnd)
        val selected = value.substring(selection).takeIf(String::isNotBlank) ?: return null
        BubbleCapture(windowId, pkg, selected, this, true, value, selection, anchor = anchor)
    } else {
        BubbleCapture(windowId, pkg, value, this, descriptionSource = fromDescription, anchor = anchor)
    }
}

// Virtual editors can expose a text input type or EditText role and SET_TEXT without
// reporting isEditable. Recognize them for reading, while keeping writes stricter.
private fun Node.bubbleEditor(): Boolean = isVisibleToUser &&
    (isEditable || (isEnabled && (inputType != InputType.TYPE_NULL || className?.toString() == "android.widget.EditText") &&
        actionList.any { it.id == Node.ACTION_SET_TEXT }))

private fun Node.writable(): Boolean =
    isFocused && isEditable && isEnabled && isVisibleToUser && actionList.any { it.id == Node.ACTION_SET_TEXT }

private fun Node.availableText(allowDescription: Boolean = false): String? =
    readableText(descriptions = allowDescription)

private fun Node.hasPrivateAncestor(): Boolean {
    var node: Node? = this
    repeat(50) {
        val current = node ?: return false
        if (current.privateNode()) return true
        node = current.parent
    }
    return node != null
}

internal fun Node.privateNode(): Boolean {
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
