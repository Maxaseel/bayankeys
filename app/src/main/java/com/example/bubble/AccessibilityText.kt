package com.example.bubble

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo as Node
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class AccessibleText(val text: String, val bounds: Rect)

@Suppress("DEPRECATION")
internal fun Node.releaseNode() {
    if (Build.VERSION.SDK_INT < 33) recycle()
}

internal fun Node.readableText(descriptions: Boolean, hints: Boolean = false): String? {
    if (!isVisibleToUser) return null
    val showingHint = Build.VERSION.SDK_INT >= 26 && isShowingHintText
    if (!showingHint) text?.takeIf { it.isNotBlank() }?.let { return it.toString() }
    if (hints && Build.VERSION.SDK_INT >= 26) {
        hintText?.takeIf { it.isNotBlank() }?.let { return it.toString() }
        if (showingHint) return text?.takeIf { it.isNotBlank() }?.toString()
    }
    if (showingHint || isEditable) return null
    if (hints && Build.VERSION.SDK_INT >= 28) {
        paneTitle?.takeIf { it.isNotBlank() }?.let { return it.toString() }
    }
    if (!descriptions || isCheckable || className?.toString() in nonTextRoles) return null
    return contentDescription?.toString()?.takeIf { it.any(Char::isLetterOrDigit) }
}

private val nonTextRoles = setOf("android.widget.ImageView", "android.widget.ImageButton",
    "android.widget.Button", "android.widget.ProgressBar", "android.widget.SeekBar")

private class Branch(val node: Node, val start: Int) {
    var entered = false
    var child = 0
    var protectedChild = false
}

// Borrow the root. Only detached text and screen coordinates leave this traversal.
internal suspend fun Node.visibleTextBlocks(diagnostics: AccessibilityReadDiagnostics? = null): List<AccessibleText> {
    val owner = packageName?.toString() ?: run {
        diagnostics?.count(AccessibilityReadDiagnostics.Reason.OWNER_UNAVAILABLE)
        return emptyList()
    }
    val blocks = mutableListOf<AccessibleText>()
    val stack = ArrayDeque<Branch>()
    val ancestors = HashSet<Node>()
    ancestors.add(this)
    stack.addLast(Branch(this, 0))
    val context = currentCoroutineContext()
    try {
        while (stack.isNotEmpty()) {
            context.ensureActive()
            val branch = stack.last()
            val node = branch.node
            if (!branch.entered) {
                branch.entered = true
                diagnostics?.let { it.visited++ }
                val blocked = when {
                    node.windowId != windowId || node.packageName?.toString() != owner ->
                        AccessibilityReadDiagnostics.Reason.DIFFERENT_WINDOW_OR_PACKAGE
                    node.privateNode() -> AccessibilityReadDiagnostics.Reason.PROTECTED
                    else -> null
                }
                if (blocked != null) {
                    diagnostics?.count(blocked)
                    stack.removeLast()
                    ancestors.remove(node)
                    stack.lastOrNull()?.protectedChild = true
                    if (node !== this) node.releaseNode()
                    continue
                }
            }
            if (branch.child < node.childCount) {
                val child = node.getChild(branch.child++)
                if (child == null || !ancestors.add(child)) {
                    // A missing or cyclic branch must not expose a merged ancestor label.
                    branch.protectedChild = true
                    diagnostics?.count(if (child == null) AccessibilityReadDiagnostics.Reason.CHILD_UNAVAILABLE
                        else AccessibilityReadDiagnostics.Reason.CYCLE)
                    if (child != null && stack.none { it.node === child }) child.releaseNode()
                    continue
                }
                stack.addLast(Branch(child, blocks.size))
                continue
            }
            if (!branch.protectedChild) {
                val children = blocks.subList(branch.start, blocks.size)
                val value = node.readableText(descriptions = children.isEmpty(), hints = children.isEmpty())?.trim()
                if (value != null) {
                    diagnostics?.let { it.withText++ }
                    val bounds = Rect().also(node::getBoundsInScreen)
                    if (!children.repeatLabel(value)) {
                        blocks += AccessibleText(value, bounds)
                    } else diagnostics?.count(AccessibilityReadDiagnostics.Reason.DUPLICATE)
                } else diagnostics?.count(if (node.isVisibleToUser) AccessibilityReadDiagnostics.Reason.NO_ELIGIBLE_TEXT
                    else AccessibilityReadDiagnostics.Reason.INVISIBLE)
            } else diagnostics?.count(AccessibilityReadDiagnostics.Reason.UNSAFE_MERGED_LABEL)
            stack.removeLast()
            ancestors.remove(node)
            if (branch.protectedChild) stack.lastOrNull()?.protectedChild = true
            if (node !== this) node.releaseNode()
        }
    } finally {
        stack.forEach { if (it.node !== this) it.node.releaseNode() }
    }
    val rtl = layoutDirectionForText(blocks)
    val distinct = blocks.distinct()
    diagnostics?.let {
        it.extracted = distinct.size
        it.count(AccessibilityReadDiagnostics.Reason.DUPLICATE, blocks.size - distinct.size)
    }
    return distinct.sortedWith(compareBy<AccessibleText> { it.bounds.top }
        .thenBy { if (rtl) -it.bounds.right else it.bounds.left })
}

private val whitespace = Regex("\\s+")

private fun List<AccessibleText>.repeatLabel(label: String): Boolean {
    if (isEmpty()) return false
    if (any { it.text == label }) return true
    val normalized = label.replace(whitespace, " ")
    if (sumOf { it.text.length } + size - 1 > label.length && none { whitespace.containsMatchIn(it.text) }) return false
    return sortedWith(compareBy<AccessibleText> { it.bounds.top }.thenBy { it.bounds.left })
        .joinToString(" ") { it.text }.replace(whitespace, " ") == normalized
}

private fun layoutDirectionForText(blocks: List<AccessibleText>): Boolean {
    for (block in blocks) for (char in block.text) {
        when (Character.getDirectionality(char)) {
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
            Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
        }
    }
    return false
}
