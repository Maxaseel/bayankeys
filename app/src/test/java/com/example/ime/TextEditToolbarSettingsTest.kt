package com.example.ime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import com.example.data.model.ToolbarAction
import com.example.data.model.ToolbarVisibilityConfig
import com.example.data.model.isQuickInputTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TextEditToolbarSettingsTest {
    @Test fun oldOrderUpgradesAndTextEditCanBeMovedHiddenAndRestored() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        // A stored order predating the text edit action, with quick tools disabled.
        val oldOrder = listOf(ToolbarAction.CLIPBOARD, ToolbarAction.TRANSLATE,
            ToolbarAction.QUICK_TOOLS, ToolbarAction.PROOFREAD, ToolbarAction.SETTINGS)
        val imported = JSONArray()
            .put(JSONObject().put("name", "tb_order").put("type", "string")
                .put("value", oldOrder.joinToString(",") { it.id }))
            .put(JSONObject().put("name", "tb_hidden").put("type", "string")
                .put("value", ToolbarAction.QUICK_TOOLS.id))
        settings.importSettingsJson(imported)

        val initial = settings.toolbarVisibilityFlow.first()
        assertEquals(oldOrder, initial.order.filter { it in oldOrder })
        assertEquals(1, initial.order.count { it == ToolbarAction.TEXT_EDIT })
        assertTrue(initial.isVisible(ToolbarAction.TEXT_EDIT))
        assertTrue(initial.visibleToolbarActions().contains(ToolbarAction.TEXT_EDIT))
        assertFalse(ToolbarAction.TEXT_EDIT.isQuickInputTool)
        assertTrue(initial.isVisible(ToolbarAction.QUICK_TOOLS))
        assertFalse(initial.showQuickTools)

        settings.updateToolbarVisibility {
            it.moveActionTo(ToolbarAction.TEXT_EDIT, 0)
                .withVisibility(ToolbarAction.TEXT_EDIT, false)
        }
        val reopened = SettingsRepository(context).toolbarVisibilityFlow.first()
        assertEquals(ToolbarAction.TEXT_EDIT, reopened.order.first())
        assertFalse(reopened.isVisible(ToolbarAction.TEXT_EDIT))
        assertFalse(reopened.visibleToolbarActions().contains(ToolbarAction.TEXT_EDIT))
        assertTrue(reopened.isVisible(ToolbarAction.CLIPBOARD))
        assertTrue(reopened.isVisible(ToolbarAction.TRANSLATE))
        assertTrue(reopened.visibleToolbarActions().contains(ToolbarAction.QUICK_TOOLS))

        settings.updateToolbarVisibility { it.withVisibility(ToolbarAction.TEXT_EDIT, true) }
        val shown = SettingsRepository(context).toolbarVisibilityFlow.first()
        assertEquals(ToolbarAction.TEXT_EDIT, shown.visibleToolbarActions().first())
        assertFalse(shown.showQuickTools)
        assertEquals(1, shown.visibleToolbarActions().count { it == ToolbarAction.TEXT_EDIT })
    }

    @Test fun rapidReorderingKeepsEveryMove() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        settings.updateToolbarVisibility { it.moveActionTo(ToolbarAction.TEXT_EDIT, 0) }
        coroutineScope {
            repeat(10) {
                launch(Dispatchers.Default) {
                    settings.updateToolbarVisibility { config ->
                        config.moveAction(ToolbarAction.TEXT_EDIT, 1)
                    }
                }
            }
        }
        assertEquals(10, settings.toolbarVisibilityFlow.first().order.indexOf(ToolbarAction.TEXT_EDIT))
    }

    @Test fun newInstallDisplaysEditableTextEditInMainActions() {
        val config = ToolbarVisibilityConfig()
        assertTrue(config.visibleToolbarActions().contains(ToolbarAction.TEXT_EDIT))
        assertFalse(ToolbarAction.isPermanent(ToolbarAction.TEXT_EDIT))
        assertTrue(ToolbarAction.isPermanent(ToolbarAction.QUICK_TOOLS))
        assertTrue(config.withVisibility(ToolbarAction.TEXT_EDIT, false)
            .visibleToolbarActions().none { it == ToolbarAction.TEXT_EDIT })
    }
}
