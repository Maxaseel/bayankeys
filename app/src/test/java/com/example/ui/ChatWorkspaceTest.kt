package com.example.ui

import com.example.data.model.AiProviderConfig
import com.example.data.remote.ChatStreamEvent
import com.example.bubble.LensChatIndicator
import com.example.bubble.lensChatIndicator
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
                    { _, _ -> foregroundStarts++; true }, { PausedRequest().also(requests::add) }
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
                    { _, _ -> true }, { PausedRequest().also(requests::add) }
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
    @Test fun minimizedLensKeepsItsDraftAndFlushesBufferedReplyWhenStopped() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            withTimeout(5_000) {
                val other = PausedRequest()
                val buffered = CompletableDeferred<Unit>()
                val pending = CompletableDeferred<Unit>()
                val lens = object : ChatRequest {
                    override fun stream(
                        prompt: String, attachments: List<ChatAttachment>, config: AiProviderConfig,
                        webSearchEnabled: Boolean, searchQuery: String, deepThinkingEnabled: Boolean
                    ) = flow {
                        emit(ChatStreamEvent.Answer("Partial reply"))
                        buffered.complete(Unit)
                        pending.await()
                    }

                    override fun cancel() = Unit
                }
                val requests = listOf(other, lens).iterator()
                val saved = mutableListOf<ChatSession>()
                val workspace = ChatWorkspace(scope, flowOf(emptyList()), { saved += it },
                    { _, _ -> }, {}, { _, _ -> true }, { requests.next() })
                val config = AiProviderConfig()
                val active = workspace.state.value.activeId
                workspace.send("Main chat", emptyList(), config, false, false)
                val lensId = workspace.lensWindow()
                workspace.setLensDraft(lensId, "Draft")
                workspace.showLensWindow(true)
                workspace.send("Lens question", emptyList(), config, false, false, lensId)
                workspace.showLensWindow(false)
                buffered.await()

                assertEquals(active, workspace.state.value.activeId)
                assertFalse(workspace.state.value.windows.getValue(lensId).open)
                assertEquals("", workspace.state.value.windows.getValue(lensId).messages.last().text)
                workspace.stop(lensId)
                val stopped = workspace.state.value.windows.getValue(lensId)
                assertEquals("Draft", stopped.draft)
                assertEquals("Partial reply", stopped.messages.last().text)
                assertTrue(stopped.messages.last().responseIncomplete)
                assertFalse(stopped.busy)
                assertTrue(workspace.state.value.active.busy)
                assertFalse(other.cancelled)
                assertFalse(saved.any { it.id == lensId })

                assertTrue(workspace.moveLensToHistory(lensId))
                assertNull(workspace.state.value.windows[lensId])
                assertEquals("Partial reply", saved.last().messages.last().text)
                assertEquals(active, workspace.state.value.activeId)
            }
        } finally { scope.cancel() }
    }

    @Test fun timeoutOnlyInterruptsMatchingRequestAndRetainsUnpublishedReply() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            withTimeout(5_000) {
                val buffered = CompletableDeferred<Unit>()
                val pending = CompletableDeferred<Unit>()
                var token = 0L
                val workspace = ChatWorkspace(scope, flowOf(emptyList()), {}, { _, _ -> }, {},
                    { _, generation -> token = generation; false }, {
                        object : ChatRequest {
                            override fun stream(
                                prompt: String, attachments: List<ChatAttachment>, config: AiProviderConfig,
                                webSearchEnabled: Boolean, searchQuery: String, deepThinkingEnabled: Boolean
                            ) = flow {
                                emit(ChatStreamEvent.Answer("Keep me"))
                                buffered.complete(Unit)
                                pending.await()
                            }

                            override fun cancel() = Unit
                        }
                    })
                val lensId = workspace.lensWindow()
                workspace.send("Question", emptyList(), AiProviderConfig(), false, false, lensId)
                buffered.await()
                assertTrue(workspace.state.value.windows.getValue(lensId).backgroundUnavailable)
                workspace.backgroundTimedOut(lensId, token - 1)
                assertTrue(workspace.state.value.windows.getValue(lensId).busy)
                workspace.backgroundTimedOut(lensId, token)
                val stopped = workspace.state.value.windows.getValue(lensId)
                assertFalse(stopped.busy)
                assertEquals("Keep me", stopped.messages.last().text)
                assertTrue(stopped.messages.last().responseIncomplete)
                assertTrue(stopped.lensUnread)
            }
        } finally { scope.cancel() }
    }

    @Test fun hiddenLensPublishesFinalReplyAndClearsUnreadWhenReopened() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            withTimeout(5_000) {
                val request = PausedRequest()
                val workspace = ChatWorkspace(scope, flowOf(emptyList()), {}, { _, _ -> }, {},
                    { _, _ -> true }, { request })
                val lensId = workspace.lensWindow()
                workspace.send("Question", emptyList(), AiProviderConfig(), false, false, lensId)
                workspace.showLensWindow(false)
                request.started.await()
                request.reply.complete("Full reply")
                workspace.state.first { !it.windows.getValue(lensId).busy }
                assertEquals("Full reply", workspace.state.value.windows.getValue(lensId).messages.last().text)
                assertTrue(workspace.state.value.windows.getValue(lensId).lensUnread)
                workspace.showLensWindow(true)
                assertFalse(workspace.state.value.windows.getValue(lensId).lensUnread)
            }
        } finally { scope.cancel() }
    }

    @Test fun transferringBusyLensKeepsTheRequestAndDraftInTheSameTab() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            withTimeout(5_000) {
                val request = PausedRequest()
                val workspace = ChatWorkspace(scope, flowOf(emptyList()), {}, { _, _ -> }, {},
                    { _, _ -> true }, { request })
                val id = workspace.lensWindow()
                workspace.send("Question", emptyList(), AiProviderConfig(), false, false, id)
                request.started.await()
                workspace.setLensDraft(id, "Next question")
                assertTrue(workspace.transferLens(id, activate = true))
                assertTrue(workspace.state.value.active.busy)
                assertFalse(workspace.transferLens(id, activate = true))
                request.reply.complete("Full reply")
                val result = workspace.state.first { !it.windows.getValue(id).busy }
                assertEquals(id, result.activeId)
                assertEquals("Full reply", result.active.messages.last().text)
                assertEquals("Next question", result.active.draft)
            }
        } finally { scope.cancel() }
    }

    @Test fun minimizedBusyLensUsesStaticDotWhenAnimationIsDisabled() {
        assertEquals(LensChatIndicator.PULSE, lensChatIndicator(true, false, false, true))
        assertEquals(LensChatIndicator.DOT, lensChatIndicator(true, false, false, false))
        assertEquals(LensChatIndicator.DOT, lensChatIndicator(false, true, false, true))
        assertEquals(LensChatIndicator.NONE, lensChatIndicator(true, true, true, true))
    }
}
