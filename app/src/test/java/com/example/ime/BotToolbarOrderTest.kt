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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BotToolbarOrderTest {
    private val actions = listOf(ToolbarAction.CLIPBOARD, ToolbarAction.BOTS, ToolbarAction.TRANSLATE)
    private val bots = listOf(CustomBotItem(id = 10, name = "Bot", prompt = "Prompt"))
    private val groups = listOf(BotGroupItem(id = 1, name = "One"), BotGroupItem(id = 2, name = "Two"))
    private fun keys(saved: List<String>, currentGroups: List<BotGroupItem> = groups, currentActions: List<ToolbarAction> = actions) =
        orderedBotToolbarEntries(currentActions, bots, currentGroups, saved).map { it.key }

    @Test fun groupsMoveAcrossActionsAndBotsWithoutChangingActionOrder() {
        val initial = keys(emptyList())
        assertEquals(listOf("group:1", "group:2", "action:clipboard", "action:bots", "bot:10", "action:translate"), initial)
        val saved = moveBotGroupInToolbar(emptyList(), initial, 1, 4)
        assertEquals(listOf("group:2", "action:clipboard", "action:bots", "bot:10", "group:1", "action:translate"), keys(saved))
        assertEquals(listOf("action:clipboard", "action:bots", "bot:10", "action:translate"), keys(saved).filterNot { it.startsWith("group:") })
    }

    @Test fun hiddenGroupsAndChangedActionOrderKeepValidPositions() {
        val saved = moveBotGroupInToolbar(emptyList(), keys(emptyList()), 1, 4)
        val hidden = groups.map { if (it.id == 1L) it.copy(isVisible = false) else it }
        val visible = keys(saved, hidden)
        val reordered = moveBotGroupInToolbar(saved, visible, 2, visible.lastIndex)
        assertTrue("group:1" in reordered)
        assertEquals(listOf("action:clipboard", "action:bots", "bot:10", "group:1", "action:translate", "group:2"), keys(reordered))
        val changedActions = listOf(ToolbarAction.TRANSLATE, ToolbarAction.CLIPBOARD, ToolbarAction.BOTS)
        assertEquals(listOf("action:translate", "action:clipboard", "action:bots", "bot:10"), keys(reordered, groups, changedActions).filterNot { it.startsWith("group:") })
    }

    @Test fun orderPersistsAndIsIncludedInSettingsBackup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        val saved = moveBotGroupInToolbar(emptyList(), keys(emptyList()), 1, 4)
        settings.updateBotToolbarOrder { saved }
        assertEquals(saved, SettingsRepository(context).botToolbarOrderFlow.first())
        val backup = settings.exportSettingsJson(JSONObject())
        settings.updateBotToolbarOrder { emptyList() }
        settings.importSettingsJson(backup)
        assertEquals(saved, settings.botToolbarOrderFlow.first())
    }
}
