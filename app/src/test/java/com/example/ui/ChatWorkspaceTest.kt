package com.example.ui

import com.example.data.model.AiProviderConfig
import com.example.data.remote.ChatStreamEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatWorkspaceTest {
    private class PausedRequest : ChatRequest {
        val started = CompletableDeferred<String>()
        val reply = CompletableDeferred<String>()
        var cancelled = false
            private set

        override fun stream(
            prompt: String, attachments: List<ChatAttachment>, config: AiProviderConfig,
            webSearchEnabled: Boolean, searchQuery: String, deepThinkingEnabled: Boolean
        ) = flow {
            started.complete(prompt)
            emit(ChatStreamEvent.Answer(reply.await()))
        }

        override fun cancel() { cancelled = true }
    }

    @Test fun concurrentRepliesContinueAfterSwitchingAndClosingTabAndSaveToTheirOwnSessions() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            withTimeout(5_000) {
                val requests = mutableListOf<PausedRequest>()
                val saved = mutableMapOf<Long, ChatSession>()
                var foregroundStarts = 0
                val workspace = ChatWorkspace(
                    scope, flowOf(emptyList()), { saved[it.id] = it }, { _, _ -> }, { saved.remove(it) },
                    { foregroundStarts++ }, { PausedRequest().also(requests::add) }
                )
                val a = workspace.state.value.activeId
                workspace.send("Question A", emptyList(), AiProviderConfig(), false, false)
                val b = workspace.newWindow(false)
                workspace.send("Question B", emptyList(), AiProviderConfig(), false, false)
                workspace.close(a)
                assertEquals(2, foregroundStarts)
                assertTrue(requests[0].started.await().contains("Question A"))
                val promptB = requests[1].started.await()
                assertTrue(promptB.contains("Question B"))
                assertFalse(promptB.contains("Question A"))
                requests[0].reply.complete("Reply A")
                workspace.state.first { !it.windows.getValue(a).busy }
                assertEquals(b, workspace.state.value.activeId)
                assertTrue(workspace.state.value.active.busy)
                requests[1].reply.complete("Reply B")
                workspace.state.first { !it.active.busy }
                assertEquals("Reply A", saved[a]?.messages?.last()?.text)
                assertEquals("Reply B", saved[b]?.messages?.last()?.text)
                workspace.open(saved.getValue(a))
                assertEquals("Reply A", workspace.state.value.active.messages.last().text)
            }
        } finally { scope.cancel() }
    }

    @Test fun stoppingOneChatDoesNotCancelTheOtherAndTemporaryChatIsNotSaved() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            withTimeout(5_000) {
                val requests = mutableListOf<PausedRequest>()
                val saved = mutableMapOf<Long, ChatSession>()
                val workspace = ChatWorkspace(
                    scope, flowOf(emptyList()), { saved[it.id] = it }, { _, _ -> }, { saved.remove(it) },
                    {}, { PausedRequest().also(requests::add) }
                )
                val a = workspace.state.value.activeId
                workspace.send("Question A", emptyList(), AiProviderConfig(), false, false)
                val b = workspace.newWindow(true)
                workspace.send("Private question", emptyList(), AiProviderConfig(), false, false)
                workspace.select(a)
                workspace.stopActive()
                assertTrue(requests[0].cancelled)
                assertFalse(requests[1].cancelled)
                assertFalse(workspace.state.value.active.busy)
                requests[1].reply.complete("Private reply")
                workspace.state.first { !it.windows.getValue(b).busy }
                assertNull(saved[b])
                assertEquals("Private reply", workspace.state.value.windows[b]?.messages?.last()?.text)
            }
        } finally { scope.cancel() }
    }
}
