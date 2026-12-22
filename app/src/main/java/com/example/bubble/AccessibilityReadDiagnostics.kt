package com.example.bubble

import android.os.SystemClock
import android.util.Log
import java.util.EnumMap

/** Counts and platform metadata only. Never pass node text or exception messages here. */
internal class AccessibilityReadDiagnostics {
    enum class Reason(val branch: Boolean = false) {
        LOCKED, DISABLED, NON_APP_WINDOW, NO_FOCUSED_APP,
        ROOT_UNAVAILABLE(true), OWNER_UNAVAILABLE(true), EXCLUDED_APP,
        DIFFERENT_WINDOW_OR_PACKAGE(true), PROTECTED(true), CHILD_UNAVAILABLE(true), CYCLE(true),
        INVISIBLE, NO_ELIGIBLE_TEXT, UNSAFE_MERGED_LABEL, DUPLICATE,
        WINDOW_CHANGED, READ_ERROR
    }

    enum class Status { COMPLETE, UNAVAILABLE, CANCELLED, ERROR, DISCARDED }

    private val started = SystemClock.elapsedRealtime()
    private val reasons = EnumMap<Reason, Int>(Reason::class.java)
    var targetPackage: String? = null
    var targetName: String? = null
    var visited = 0
    var withText = 0
    var extracted = 0

    fun count(reason: Reason, amount: Int = 1) {
        if (amount > 0) reasons[reason] = (reasons[reason] ?: 0) + amount
    }

    fun report(status: Status) {
        val branches = reasons.entries.sumOf { if (it.key.branch) it.value else 0 }
        val details = reasons.entries.joinToString(",") { "${it.key.name}:${it.value}" }.ifEmpty { "-" }
        Log.d(TAG, "status=$status app=\"${label(targetName ?: targetPackage)}\" package=${label(targetPackage)} " +
            "visited=$visited withText=$withText extracted=$extracted inaccessibleBranches=$branches " +
            "reasons=$details durationMs=${SystemClock.elapsedRealtime() - started}")
    }

    private fun label(value: String?) = value?.take(120)
        ?.map { if (it.isLetterOrDigit() || it in " ._-") it else '_' }?.joinToString("") ?: "unknown"

    companion object {
        const val TAG = "BayanAccessibility"
    }
}
