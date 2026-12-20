package com.example.ime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import com.example.data.model.BotGroupItem
import com.example.data.model.CustomBotItem
import com.example.data.model.ToolbarAction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BotToolbarOrderTest {
    @Test fun hidingBotAssistantKeepsIndividuallyPinnedBots() {
        val bot = CustomBotItem(id = 3, name = "Bot", prompt = "Prompt")
        val entries = orderedBotToolbarEntries(listOf(ToolbarAction.CLIPBOARD), listOf(bot), emptyList(), emptyList())
        assertTrue(entries.any { it.key == "bot:3" })
        assertFalse(entries.any { it.key == "action:bots" })
    }
    private val actions = listOf(ToolbarAction.CLIPBOARD, ToolbarAction.BOTS, ToolbarAction.TRANSLATE)
    private val bots = listOf(CustomBotItem(id = 10, name = "Bot", prompt = "Prompt"))
    private val groups = listOf(BotGroupItem(id = 1, name = "One"), BotGroupItem(id = 2, name = "Two"))
    private fun keys(saved: List<String>, currentGroups: List<BotGroupItem> = groups, currentActions: List<ToolbarAction> = actions) =
        orderedBotToolbarEntries(currentActions, bots, currentGroups, saved).map { it.key }

    @Test fun groupsMoveAcrossActionsAndBotsWithoutChangingActionOrder() {
        val initial = keys(emptyList())
        assertEquals(listOf("group:1", "group:2", "action:clipboard", "action:bots", "bot:10", "action:translate"), initial)
        val saved = moveToolbarEntry(emptyList(), initial, "group:1", 4)
        assertEquals(listOf("group:2", "action:clipboard", "action:bots", "bot:10", "group:1", "action:translate"), keys(saved))
        assertEquals(listOf("action:clipboard", "action:bots", "bot:10", "action:translate"), keys(saved).filterNot { it.startsWith("group:") })
    }

    @Test fun hiddenGroupsAndChangedActionOrderKeepValidPositions() {
        val saved = moveToolbarEntry(emptyList(), keys(emptyList()), "group:1", 4)
        val hidden = groups.map { if (it.id == 1L) it.copy(isVisible = false) else it }
        val visible = keys(saved, hidden)
        val reordered = moveToolbarEntry(saved, visible, "group:2", visible.lastIndex)
        assertTrue("group:1" in reordered)
        assertEquals(listOf("action:clipboard", "action:bots", "bot:10", "group:1", "action:translate", "group:2"), keys(reordered))
        val changedActions = listOf(ToolbarAction.TRANSLATE, ToolbarAction.CLIPBOARD, ToolbarAction.BOTS)
        assertEquals(listOf("action:translate", "action:clipboard", "action:bots", "bot:10"), keys(reordered, groups, changedActions).filterNot { it.startsWith("group:") })
    }

    @Test fun orderPersistsAndIsIncludedInSettingsBackup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        val saved = moveToolbarEntry(emptyList(), keys(emptyList()), "group:1", 4)
        settings.updateBotToolbarOrder { saved }
        assertEquals(saved, SettingsRepository(context).botToolbarOrderFlow.first())
        val backup = settings.exportSettingsJson(JSONObject())
        settings.updateBotToolbarOrder { emptyList() }
        settings.importSettingsJson(backup)
        assertEquals(saved, settings.botToolbarOrderFlow.first())
    }

    @Test fun actionsBotsAndControlsMoveAndRespectSettingsOrder() {
        val initial = orderedBotToolbarEntries(actions, bots, groups, emptyList(), showUndo = true, includeCustomize = true).map { it.key }
        val botMoved = moveToolbarEntry(emptyList(), initial, "bot:10", 0)
        val afterBot = orderedBotToolbarEntries(actions, bots, groups, botMoved, showUndo = true, includeCustomize = true).map { it.key }
        assertEquals("bot:10", afterBot.first())
        val customizeMoved = moveToolbarEntry(botMoved, afterBot, "control:customize", afterBot.lastIndex)
        val afterCustomize = orderedBotToolbarEntries(actions, bots, groups, customizeMoved, showUndo = true, includeCustomize = true).map { it.key }
        assertEquals("control:customize", afterCustomize.last())
        val actionMoved = moveToolbarEntry(customizeMoved, afterCustomize, "action:clipboard", afterCustomize.indexOf("action:translate"))
        val newActions = toolbarActionsAfterMove(actions, actionMoved, false)
        val afterAction = orderedBotToolbarEntries(newActions, bots, groups, actionMoved, showUndo = true, includeCustomize = true).map { it.key }
        assertTrue(afterAction.indexOf("action:clipboard") > afterAction.indexOf("action:translate"))
        assertEquals(listOf(ToolbarAction.BOTS, ToolbarAction.TRANSLATE, ToolbarAction.CLIPBOARD), newActions)
        val settingsReordered = listOf(ToolbarAction.TRANSLATE, ToolbarAction.CLIPBOARD, ToolbarAction.BOTS)
        val afterSettings = orderedBotToolbarEntries(settingsReordered, bots, groups, actionMoved, showUndo = true, includeCustomize = true).map { it.key }
        assertEquals(settingsReordered.map { "action:${it.id}" }, afterSettings.filter { it.startsWith("action:") })
        assertEquals("bot:10", afterSettings.first())
    }

    @Test fun arabicDragRetainsHiddenActionsAndTransientControls() {
        val existing = listOf(ToolbarAction.CLIPBOARD, ToolbarAction.TEXT_EDIT, ToolbarAction.BOTS, ToolbarAction.TRANSLATE)
        val visibleArabic = listOf(ToolbarAction.TRANSLATE, ToolbarAction.BOTS, ToolbarAction.CLIPBOARD)
        val initial = orderedBotToolbarEntries(visibleArabic, bots, groups, emptyList(), showUndo = true, includeCustomize = true).map { it.key }
        val moved = moveToolbarEntry(emptyList(), initial, "action:translate", initial.indexOf("action:clipboard"))
        val updated = toolbarActionsAfterMove(existing, moved, true)
        assertEquals(listOf(ToolbarAction.TRANSLATE, ToolbarAction.TEXT_EDIT, ToolbarAction.CLIPBOARD, ToolbarAction.BOTS), updated)
        val withoutUndo = orderedBotToolbarEntries(updated.filter { it != ToolbarAction.TEXT_EDIT }.asReversed(), bots, groups, moved, showUndo = false, includeCustomize = true).map { it.key }
        val reordered = moveToolbarEntry(moved, withoutUndo, "group:1", withoutUndo.lastIndex)
        assertTrue("control:undo" in reordered)
        assertTrue("control:undo" in orderedBotToolbarEntries(updated.filter { it != ToolbarAction.TEXT_EDIT }.asReversed(), bots, groups, reordered, showUndo = true, includeCustomize = true).map { it.key })
    }

    @Test fun movingActionPersistsBothOrdersAtomically() = runBlocking {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        settings.updateToolbarVisibility { it.copy(order = actions, hiddenActions = emptySet()) }
        val current = keys(emptyList())
        settings.updateToolbarOrderAndActions { saved, config ->
            val moved = moveToolbarEntry(saved, current, "action:clipboard", current.lastIndex)
            moved to toolbarActionsAfterMove(config.order, moved.filter { it in current }, false)
        }
        val reopened = SettingsRepository(ApplicationProvider.getApplicationContext())
        assertEquals(listOf(ToolbarAction.BOTS, ToolbarAction.TRANSLATE, ToolbarAction.CLIPBOARD), reopened.toolbarVisibilityFlow.first().order.filter { it in actions })
        assertEquals("action:clipboard", reopened.botToolbarOrderFlow.first().last())
    }

    @Test fun quickToolAndTransientIconsCanBeReordered() {
        val withQuickTool = actions + ToolbarAction.TOOL_COPY
        val initial = orderedBotToolbarEntries(withQuickTool, bots, groups, emptyList(), showUndo = true, showIncognito = true, includeCustomize = true).map { it.key }
        val movedUndo = moveToolbarEntry(emptyList(), initial, "control:undo", 0)
        val reordered = orderedBotToolbarEntries(withQuickTool, bots, groups, movedUndo, showUndo = true, showIncognito = true, includeCustomize = true).map { it.key }
        assertEquals("control:undo", reordered.first())
        val movedBadge = moveToolbarEntry(movedUndo, reordered, "control:incognito", 1)
        val afterBadge = orderedBotToolbarEntries(withQuickTool, bots, groups, movedBadge, showUndo = true, showIncognito = true, includeCustomize = true).map { it.key }
        assertEquals("control:incognito", afterBadge[1])
        val movedQuick = moveToolbarEntry(movedBadge, afterBadge, "action:quick_copy", 0)
        val newActions = toolbarActionsAfterMove(withQuickTool, movedQuick.filter { it in afterBadge }, false)
        assertEquals(ToolbarAction.TOOL_COPY, newActions.first())
    }

    @Test fun movingAnIconPreservesDefaultHiddenQuickTools() = runBlocking {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        settings.importSettingsJson(JSONArray(), JSONObject())
        val before = settings.toolbarVisibilityFlow.first()
        assertTrue(ToolbarAction.TOOL_COPY in before.hiddenActions)
        settings.updateToolbarOrderAndActions { _, config ->
            listOf("control:customize") to config.order
        }
        assertEquals(before.hiddenActions, settings.toolbarVisibilityFlow.first().hiddenActions)
        assertEquals(before.order, settings.toolbarVisibilityFlow.first().order)
    }
}
