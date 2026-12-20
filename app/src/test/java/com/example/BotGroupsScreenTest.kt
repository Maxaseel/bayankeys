package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.example.data.model.BotGroupItem
import com.example.data.model.CustomBotItem
import com.example.ui.screens.BotAssistantHubScreen
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BotGroupsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun createGroupManageMembersAndReturnToAllBots() {
        val groups = mutableStateListOf<BotGroupItem>()
        val bots = mutableStateListOf(
            CustomBotItem(id = 1, name = "First bot", prompt = "one", updatedAt = 1),
            CustomBotItem(id = 2, name = "Second bot", prompt = "two", updatedAt = 2)
        )
        compose.setContent {
            MaterialTheme {
                BotAssistantHubScreen(
                    isAr = false, customBots = bots, botGroups = groups,
                    botTestBusy = false, botTestResult = null,
                    onBack = {}, onCreateBotClick = { _ -> }, onEditBotClick = {}, onTogglePinBot = {},
                    onDeleteBot = {},
                    onCreateBotGroup = { name -> groups.add(BotGroupItem(id = 1, name = name)); 1L },
                    onDeleteBotGroup = { id -> groups.removeAll { it.id == id } },
                    onChangeBotGroup = { id, group ->
                        val index = bots.indexOfFirst { it.id == id }
                        bots[index] = bots[index].copy(groupId = group)
                    },
                    onToggleBotVisibility = { id ->
                        val index = bots.indexOfFirst { it.id == id }
                        bots[index] = bots[index].copy(isVisible = !bots[index].isVisible)
                    },
                    onToggleGroupVisibility = { id ->
                        val index = groups.indexOfFirst { it.id == id }
                        groups[index] = groups[index].copy(isVisible = !groups[index].isVisible)
                    },
                    onReorderGroupBots = { _, ids -> ids.forEachIndexed { position, id ->
                        val index = bots.indexOfFirst { it.id == id }
                        bots[index] = bots[index].copy(sortOrder = position)
                    } },
                    onCreateWritingGroup = { 0L },
                    onTestBot = { _, _ -> }, onClearBotTestResult = {},
                    onRunBuiltinActionInPlayground = {}
                )
            }
        }

        compose.onNodeWithTag("create_bot_group_button").performClick()
        compose.onNodeWithText("Group name").performTextInput("Work")
        compose.onNodeWithText("Create", useUnmergedTree = true).performClick()
        compose.onNodeWithTag("manage_bot_group_1").performClick()
        compose.onNodeWithTag("group_member_1").performClick()
        compose.onNodeWithTag("group_member_2").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithTag("bots_hub_list").performScrollToNode(hasTestTag("custom_bot_card_1"))
        compose.onNodeWithTag("custom_bot_card_1").assertExists()
        compose.onNodeWithTag("toggle_bot_visibility_1").performClick()
        compose.onNodeWithTag("move_bot_up_1").performClick()
        compose.runOnIdle {
            assertFalse(bots.first { it.id == 1L }.isVisible)
            assertEquals(0, bots.first { it.id == 1L }.sortOrder)
            assertEquals(1, bots.first { it.id == 2L }.sortOrder)
        }
        compose.onNodeWithTag("custom_bot_card_1").performTouchInput {
            down(center)
            advanceEventTime(800)
            moveBy(Offset(0f, 500f))
            up()
        }
        compose.runOnIdle {
            assertEquals(1, bots.first { it.id == 1L }.sortOrder)
            assertEquals(0, bots.first { it.id == 2L }.sortOrder)
        }
        compose.onNodeWithTag("bots_hub_list").performScrollToNode(hasText("Work"))
        compose.onNodeWithTag("manage_bot_group_1").performClick()
        compose.onNodeWithTag("group_member_2").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("bots_hub_list").performScrollToNode(hasTestTag("custom_bot_card_2"))
        compose.onNodeWithTag("custom_bot_card_2").assertExists()
        compose.onNodeWithTag("toggle_bot_visibility_2").performClick()
        compose.runOnIdle { assertFalse(bots.first { it.id == 2L }.isVisible) }
        compose.onNodeWithTag("toggle_bot_visibility_2").performClick()
        compose.onNodeWithTag("bots_hub_list").performScrollToNode(hasTestTag("bot_group_1"))
        compose.onNodeWithTag("toggle_group_visibility_1").performClick()
        compose.runOnIdle {
            assertFalse(groups.first().isVisible)
            assertEquals(true, bots.first { it.id == 2L }.isVisible)
        }
        compose.onNodeWithTag("bot_group_menu_1").performClick()
        compose.onNodeWithText("Manage group members").performClick()
        compose.onNodeWithText("Members of Work").assertExists()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithTag("bot_group_menu_1").performClick()
        compose.onNodeWithText("Delete group").performClick()
        compose.onNodeWithText("Delete group?").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertEquals(1, groups.size) }
    }
}
