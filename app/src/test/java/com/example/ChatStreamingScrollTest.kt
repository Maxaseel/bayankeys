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
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.example.data.model.AiProviderConfig
import com.example.ui.ChatMessage
import com.example.ui.FetchedModelsState
import com.example.ui.screens.ChatScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChatStreamingScrollTest {
    @get:Rule val compose = createComposeRule()

    @Test fun expandedComposerPreservesDraftAndSelectionAndCanSend() {
        var sent = ""
        compose.setContent {
            MaterialTheme {
                ChatScreen(
                    isAr = false, messages = emptyList(), sessions = emptyList(), activeChatSessionId = 1L,
                    isBusy = false, errorMessage = null, temporaryChat = false, chatAiConfig = AiProviderConfig(),
                    webSearchEnabled = false, deepThinkingEnabled = false, showReasoning = true,
                    chatModelsState = FetchedModelsState.Idle, chatModelPricing = emptyMap(),
                    chatModelCapabilities = emptyMap(), customProviders = emptyList(),
                    onSelectChatAiProvider = {}, onSelectSavedChatCustomProvider = {}, onSelectChatAiModel = {},
                    onSaveChatAiCredentials = { _, _ -> }, onFetchChatModels = {},
                    onSend = { text, _ -> sent = text },
                    onToggleWebSearch = {}, onToggleDeepThinking = {}, onToggleReasoningVisibility = {},
                    onOpenAiSettings = {}, onStopGeneration = {}, onRegenerate = {}, onContinueResponse = {},
                    onClear = {}, onStartNewChat = {}, onOpenSession = {},
                    onTogglePinSession = {}, onDeleteSession = {}
                )
            }
        }
        compose.onNodeWithTag("compact_chat_editor").performTextInput("Hello world")
        compose.onNodeWithTag("compact_chat_editor").performTextInputSelection(TextRange(5))
        compose.onNodeWithContentDescription("Expand message editor").performClick()
        compose.onNodeWithTag("expanded_chat_editor").assertTextContains("Hello world")
        compose.onNodeWithTag("expanded_chat_editor").assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(5)))
        compose.onNodeWithTag("expanded_chat_editor").performTextInput(" beautiful")
        compose.onNodeWithContentDescription("Collapse message editor").performClick()
        compose.onNodeWithTag("compact_chat_editor").assertTextContains("Hello beautiful world")
        compose.onNodeWithContentDescription("Expand message editor").performClick()
        compose.onNodeWithText("Send").performClick()
        compose.runOnIdle { assertEquals("Hello beautiful world", sent) }
        compose.onNodeWithTag("compact_chat_editor").assertTextContains("")
    }

    @Test fun searchCanOpenChatSettingsWithoutChangingThem() {
        var request by mutableStateOf(1)
        compose.setContent {
            MaterialTheme {
                ChatScreen(
                    isAr = false, messages = emptyList(), sessions = emptyList(), activeChatSessionId = null,
                    isBusy = false, errorMessage = null, temporaryChat = false, chatAiConfig = AiProviderConfig(),
                    searchRequestId = request, searchGroup = "settings", onSearchConsumed = { request = 0 },
                    webSearchEnabled = false, deepThinkingEnabled = false, showReasoning = true,
                    chatModelsState = FetchedModelsState.Idle, chatModelPricing = emptyMap(),
                    chatModelCapabilities = emptyMap(), customProviders = emptyList(),
                    onSelectChatAiProvider = {}, onSelectSavedChatCustomProvider = {}, onSelectChatAiModel = {},
                    onSaveChatAiCredentials = { _, _ -> }, onFetchChatModels = {}, onSend = { _, _ -> },
                    onToggleWebSearch = {}, onToggleDeepThinking = {}, onToggleReasoningVisibility = {},
                    onOpenAiSettings = {}, onStopGeneration = {}, onRegenerate = {}, onContinueResponse = {},
                    onClear = {}, onStartNewChat = {}, onOpenSession = {},
                    onTogglePinSession = {}, onDeleteSession = {}
                )
            }
        }
        compose.onNodeWithText("Show reasoning section").assertIsDisplayed()
        compose.onNodeWithText("Configure web search provider").assertExists()
        compose.onNodeWithText("Careful response mode").assertDoesNotExist()
        compose.onNodeWithText("Web search").assertDoesNotExist()
        compose.runOnIdle { org.junit.Assert.assertEquals(0, request) }
    }

    @Config(qualifiers = "w400dp-h900dp")
    @Test fun longMessageCanExpandAndFoldAgainWhileShortMessageHasNoToggle() {
        var message by mutableStateOf(ChatMessage(1, "Hello", isUser = true))
        compose.setContent {
            MaterialTheme {
                ChatScreen(
                    isAr = false, messages = listOf(message), sessions = emptyList(), activeChatSessionId = 1,
                    isBusy = false, errorMessage = null, temporaryChat = false, chatAiConfig = AiProviderConfig(),
                    webSearchEnabled = false, deepThinkingEnabled = false, showReasoning = true,
                    chatModelsState = FetchedModelsState.Idle, chatModelPricing = emptyMap(),
                    chatModelCapabilities = emptyMap(), customProviders = emptyList(),
                    onSelectChatAiProvider = {}, onSelectSavedChatCustomProvider = {}, onSelectChatAiModel = {},
                    onSaveChatAiCredentials = { _, _ -> }, onFetchChatModels = {}, onSend = { _, _ -> },
                    onToggleWebSearch = {}, onToggleDeepThinking = {}, onToggleReasoningVisibility = {},
                    onOpenAiSettings = {}, onStopGeneration = {}, onRegenerate = {}, onContinueResponse = {},
                    onClear = {}, onStartNewChat = {}, onOpenSession = {},
                    onTogglePinSession = {}, onDeleteSession = {}
                )
            }
        }
        compose.onNodeWithText("Hello").assertIsDisplayed()
        compose.onNodeWithContentDescription("Expand text").assertDoesNotExist()
        val longText = (1..8).joinToString("\n") { "Message line $it" }
        compose.runOnIdle { message = message.copy(text = longText) }
        fun visibleLineCount(): Int {
            val layouts = mutableListOf<TextLayoutResult>()
            val textNode = compose.onNodeWithText(longText).fetchSemanticsNode()
            check(textNode.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts) == true)
            return layouts.single().lineCount
        }
        assertEquals(5, visibleLineCount())
        compose.onNodeWithContentDescription("Expand text").performClick()
        assertEquals(8, visibleLineCount())
        compose.onNodeWithContentDescription("Collapse text").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithTag("chat_messages").performScrollToIndex(0)
        assertEquals(5, visibleLineCount())
        compose.onNodeWithContentDescription("Expand text").assertExists()
    }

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
                    onClear = {}, onStartNewChat = {}, onOpenSession = {},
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
