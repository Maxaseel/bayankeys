package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.example.data.model.AiProviderConfig
import com.example.ui.ChatMessage
import com.example.ui.FetchedModelsState
import com.example.ui.screens.ChatScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChatStreamingScrollTest {
    @get:Rule val compose = createComposeRule()

    @Test fun followsGrowingAnswerButRespectsUserScrollingUp() {
        val history = (1L..16L).map { ChatMessage(it, "Earlier message $it", isUser = true) }
        var answer by mutableStateOf("Initial answer. ")
        compose.setContent {
            MaterialTheme {
                ChatScreen(
                    isAr = false, messages = history + ChatMessage(17, answer, isUser = false),
                    sessions = emptyList(), activeChatSessionId = 1, isBusy = true, errorMessage = null,
                    temporaryChat = false, chatAiConfig = AiProviderConfig(), webSearchEnabled = false,
                    deepThinkingEnabled = false, showReasoning = true, chatModelsState = FetchedModelsState.Idle,
                    chatModelPricing = emptyMap(), chatModelCapabilities = emptyMap(), customProviders = emptyList(),
                    onSelectChatAiProvider = {}, onSelectSavedChatCustomProvider = {}, onSelectChatAiModel = {},
                    onSaveChatAiCredentials = { _, _ -> }, onFetchChatModels = {}, onSend = { _, _ -> },
                    onToggleWebSearch = {}, onToggleDeepThinking = {}, onToggleReasoningVisibility = {},
                    onOpenAiSettings = {}, onStopGeneration = {}, onRegenerate = {}, onContinueResponse = {},
                    onClear = {}, onLeaveChat = {}, onStartNewChat = {}, onOpenSession = {},
                    onTogglePinSession = {}, onDeleteSession = {}
                )
            }
        }
        repeat(4) {
            compose.runOnIdle { answer += "A longer sentence from the provider. ".repeat(15) }
            compose.onNodeWithText("Thinking…").assertIsDisplayed()
        }
        compose.onNodeWithTag("chat_messages").performTouchInput { swipeDown(); swipeDown() }
        compose.onNodeWithContentDescription("Scroll to latest message").assertIsDisplayed()
        compose.runOnIdle { answer += "More streamed text. ".repeat(15) }
        compose.onNodeWithContentDescription("Scroll to latest message").assertIsDisplayed()
        compose.onNodeWithContentDescription("Scroll to latest message").performClick()
        compose.onNodeWithText("Thinking…").assertIsDisplayed()
    }
}
