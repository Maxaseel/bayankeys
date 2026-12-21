package com.example.bubble

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

internal data class BubbleWindowTarget(
    val id: Int, val layer: Int, val bounds: Rect, val root: AccessibilityNodeInfo
)

internal fun bubbleWindowAt(
    windows: List<AccessibilityWindowInfo>,
    ownPackage: String,
    x: Int,
    y: Int
): BubbleWindowTarget? {
    for (window in windows.sortedByDescending { it.layer }) {
        // The lens, dock and inline surfaces are overlay windows, not text sources.
        if (window.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) continue
        val bounds = Rect().also(window::getBoundsInScreen)
        if (!bounds.contains(x, y)) continue
        // Do not read through a covering keyboard, system dialog, or inaccessible app window.
        if (window.type != AccessibilityWindowInfo.TYPE_APPLICATION) return null
        val root = window.root ?: return null
        val pkg = root.packageName?.toString() ?: return null
        if (pkg == ownPackage || pkg == "android" || pkg == "com.android.settings" ||
            pkg == "com.android.systemui" || pkg.endsWith(".permissioncontroller") ||
            pkg.endsWith(".packageinstaller")
        ) return null
        return BubbleWindowTarget(window.id, window.layer, bounds, root)
    }
    return null
}

internal fun bubbleLoadingY(frame: Rect, crop: Rect, height: Int): Int? = when {
    crop.top - height >= frame.top -> crop.top - height
    crop.bottom <= frame.bottom - height -> crop.bottom
    else -> null
}
