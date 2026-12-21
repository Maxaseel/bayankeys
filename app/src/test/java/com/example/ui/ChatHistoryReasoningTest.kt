package com.example.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChatHistoryReasoningTest {
    @Test fun concurrentSessionSavesKeepAllRepliesAndExistingPin() = runBlocking {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        val original = ChatSession(401, "First chat", emptyList(), pinned = true)
        settings.saveChatSession(original)
        val finished = (401L..407L).map { id ->
            ChatSession(id, "Chat $id", listOf(ChatMessage(id + 50, "Reply $id", isUser = false)))
        }
        finished.map { session -> async { settings.saveChatSession(session) } }.awaitAll()
        val saved = settings.chatSessionsFlow.first().associateBy { it.id }
        finished.forEach { assertEquals(it.messages, saved[it.id]?.messages) }
        assertEquals(true, saved[401]?.pinned)
    }

    @Test fun savedAndLegacyChatsKeepReasoningOutOfTheTextReusedInConversation() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        val legacy = """[{"id":1,"messages":[{"id":2,"text":"<think>ملاحظة قديمة</think>الجواب الأول","user":false}]}]"""
        settings.importSettingsJson(JSONArray().put(JSONObject()
            .put("name", "chat_sessions").put("type", "string").put("value", legacy)))
        settings.saveChatSession(ChatSession(
            id = 3, title = "Test",
            messages = listOf(ChatMessage(4, "الجواب الثاني", isUser = false, reasoning = "ملاحظة منفصلة"))
        ))
        settings.setChatShowReasoning(false)

        val reopened = SettingsRepository(context)
        val sessions = reopened.chatSessionsFlow.first().associateBy { it.id }
        val old = sessions.getValue(1).messages.single()
        val current = sessions.getValue(3).messages.single()
        assertEquals("ملاحظة قديمة", old.parsedAssistant().thinking)
        assertEquals("الجواب الأول", old.chatInputText())
        assertEquals("ملاحظة منفصلة", current.parsedAssistant().thinking)
        assertEquals("الجواب الثاني", current.chatInputText())
        assertFalse(reopened.chatShowReasoningFlow.first())
    }
}
