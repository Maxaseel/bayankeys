package com.example.ime

import com.example.data.model.BotGroupItem
import com.example.data.model.CustomBotItem
import com.example.data.model.ToolbarAction

internal sealed class BotToolbarEntry(val key: String) {
    class Action(val action: ToolbarAction) : BotToolbarEntry("action:${action.id}")
    class Bot(val bot: CustomBotItem) : BotToolbarEntry("bot:${bot.id}")
    class Group(val group: BotGroupItem) : BotToolbarEntry("group:${group.id}")
    data object Customize : BotToolbarEntry("control:customize")
    data object Undo : BotToolbarEntry("control:undo")
    data object Incognito : BotToolbarEntry("control:incognito")
}

/** Action order follows toolbar settings; other entries retain their saved positions. */
internal fun orderedBotToolbarEntries(
    actions: List<ToolbarAction>,
    pinnedBots: List<CustomBotItem>,
    groups: List<BotGroupItem>,
    savedOrder: List<String>,
    showUndo: Boolean = false,
    showIncognito: Boolean = false,
    includeCustomize: Boolean = false
): List<BotToolbarEntry> {
    val anchors = actions.flatMap { action ->
        listOf(BotToolbarEntry.Action(action)) +
            if (action == ToolbarAction.BOTS) pinnedBots.map { BotToolbarEntry.Bot(it) } else emptyList()
    } + if (ToolbarAction.BOTS !in actions) pinnedBots.map { BotToolbarEntry.Bot(it) } else emptyList()
    val visibleGroups = groups.filter { it.isVisible }.map { BotToolbarEntry.Group(it) }
    val saved = savedOrder.distinct()
    val anchorsByKey = anchors.associateBy { it.key }
    val groupsByKey = visibleGroups.associateBy { it.key }
    val placed = mutableMapOf<String?, MutableList<BotToolbarEntry.Group>>()
    saved.forEachIndexed { index, key ->
        val group = groupsByKey[key] ?: return@forEachIndexed
        val nextAnchor = saved.drop(index + 1).firstOrNull { it in anchorsByKey }
        placed.getOrPut(nextAnchor) { mutableListOf() }.add(group)
    }
    val baseline = buildList {
        addAll(visibleGroups.filter { it.key !in saved })
        if (includeCustomize) add(BotToolbarEntry.Customize)
        anchors.forEach { anchor -> addAll(placed[anchor.key].orEmpty()); add(anchor) }
        addAll(placed[null].orEmpty())
        if (showUndo) add(BotToolbarEntry.Undo)
        if (showIncognito) add(BotToolbarEntry.Incognito)
    }
    val byKey = baseline.associateBy { it.key }
    val known = saved.filter { it in byKey }.toSet()
    val before = mutableMapOf<String?, MutableList<BotToolbarEntry>>()
    baseline.forEachIndexed { index, entry ->
        if (entry.key !in known) {
            val next = baseline.drop(index + 1).firstOrNull { it.key in known }?.key
            before.getOrPut(next) { mutableListOf() }.add(entry)
        }
    }
    val merged = buildList {
        saved.filter { it in byKey }.forEach { key -> addAll(before[key].orEmpty()); add(byKey.getValue(key)) }
        addAll(before[null].orEmpty())
    }
    // Settings and language determine action order. Pinned bots, controls and groups
    // keep their independently saved slots while those action slots are updated.
    val actionsInSettings = anchors.filterIsInstance<BotToolbarEntry.Action>()
    val actionEntries = actionsInSettings.iterator()
    val result = merged.map { if (it is BotToolbarEntry.Action) actionEntries.next() else it }.toMutableList()
    val savedActions = saved.filter { key -> actionsInSettings.any { it.key == key } }
    if (savedActions.isNotEmpty() && savedActions != actionsInSettings.map { it.key }) {
        // Legacy pinned bots followed the bot action when settings changed. Once a
        // bot is dragged explicitly, it owns its position independently.
        val anchored = result.filterIsInstance<BotToolbarEntry.Bot>().filter { "free:${it.key}" !in saved }
        result.removeAll(anchored.toSet())
        val botActionIndex = result.indexOfFirst { it.key == "action:${ToolbarAction.BOTS.id}" }
        if (botActionIndex >= 0) result.addAll(botActionIndex + 1, anchored) else result.addAll(anchored)
    }
    return result
}

/** Keep hidden entries anchored so showing them again restores their position. */
internal fun moveToolbarEntry(savedOrder: List<String>, currentOrder: List<String>, key: String, targetIndex: Int): List<String> {
    val visible = currentOrder.distinct()
    val from = visible.indexOf(key)
    if (from < 0 || visible.isEmpty()) return savedOrder
    val to = targetIndex.coerceIn(0, visible.lastIndex)
    if (from == to) return savedOrder
    val moved = visible.toMutableList().apply { add(to, removeAt(from)) }
    val visibleSet = visible.toSet()
    val hiddenBefore = mutableMapOf<String?, MutableList<String>>()
    val old = savedOrder.distinct()
    old.forEachIndexed { index, entry ->
        if (entry !in visibleSet) {
            val anchor = old.drop(index + 1).firstOrNull { it in visibleSet }
            hiddenBefore.getOrPut(anchor) { mutableListOf() }.add(entry)
        }
    }
    return buildList {
        moved.forEach { entry -> addAll(hiddenBefore[entry].orEmpty()); add(entry) }
        addAll(hiddenBefore[null].orEmpty())
        if (key.startsWith("bot:") && "free:$key" !in old) add("free:$key")
    }
}

/** Convert the displayed action order back to the settings order, retaining hidden actions. */
internal fun toolbarActionsAfterMove(existing: List<ToolbarAction>, displayedKeys: List<String>, isArabicUi: Boolean): List<ToolbarAction> {
    val displayed = displayedKeys.mapNotNull { key -> key.removePrefix("action:").takeIf { key.startsWith("action:") }?.let(ToolbarAction::fromId) }.distinct()
    val inSettingsOrder = if (isArabicUi) displayed.asReversed() else displayed
    val replacements = inSettingsOrder.iterator()
    val visible = displayed.toSet()
    return existing.map { if (it in visible) replacements.next() else it }
}
