package com.example.ime

import com.example.data.model.BotGroupItem
import com.example.data.model.CustomBotItem
import com.example.data.model.ToolbarAction

internal sealed class BotToolbarEntry(val key: String) {
    class Action(val action: ToolbarAction) : BotToolbarEntry("action:${action.id}")
    class Bot(val bot: CustomBotItem) : BotToolbarEntry("bot:${bot.id}")
    class Group(val group: BotGroupItem) : BotToolbarEntry("group:${group.id}")
}

/** Keeps the saved action order authoritative while placing groups around those actions and bots. */
internal fun orderedBotToolbarEntries(
    actions: List<ToolbarAction>,
    pinnedBots: List<CustomBotItem>,
    groups: List<BotGroupItem>,
    savedOrder: List<String>
): List<BotToolbarEntry> {
    val anchors = actions.flatMap { action ->
        listOf(BotToolbarEntry.Action(action)) +
            if (action == ToolbarAction.BOTS) pinnedBots.map { BotToolbarEntry.Bot(it) } else emptyList()
    }
    val visibleGroups = groups.filter { it.isVisible }.map { BotToolbarEntry.Group(it) }
    val byKey = visibleGroups.associateBy { it.key }
    val saved = savedOrder.distinct()
    val anchorsByKey = anchors.associateBy { it.key }
    val placed = mutableMapOf<String?, MutableList<BotToolbarEntry.Group>>()
    val newGroups = visibleGroups.filter { it.key !in saved }
    saved.forEachIndexed { index, key ->
        val group = byKey[key] ?: return@forEachIndexed
        val nextAnchor = saved.drop(index + 1).firstOrNull { it in anchorsByKey }
        placed.getOrPut(nextAnchor) { mutableListOf() }.add(group)
    }
    return buildList {
        addAll(newGroups)
        anchors.forEach { anchor ->
            addAll(placed[anchor.key].orEmpty())
            add(anchor)
        }
        addAll(placed[null].orEmpty())
    }
}

/** Move only a group; keep hidden entries so showing them again restores their position. */
internal fun moveBotGroupInToolbar(
    savedOrder: List<String>,
    currentOrder: List<String>,
    groupId: Long,
    targetIndex: Int
): List<String> {
    val visible = currentOrder.distinct()
    val key = "group:$groupId"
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
    }
}
