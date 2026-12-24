package com.example.ui

import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderType
import com.example.data.remote.ChatStreamEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatWindow(
    val id: Long,
    val messages: List<ChatMessage> = emptyList(),
    val temporary: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val open: Boolean = true,
    val draft: String = "",
    val backgroundUnavailable: Boolean = false,
    val draftAttachments: List<ChatAttachment> = emptyList(),
    val lensUnread: Boolean = false
) {
    val title: String get() = messages.firstOrNull { it.isUser }?.text?.trim()?.take(48).orEmpty()
}

data class ChatWorkspaceState(
    val windows: Map<Long, ChatWindow>,
    val activeId: Long
) {
    val active: ChatWindow get() = windows.getValue(activeId)
}

internal interface ChatRequest {
    fun stream(
        prompt: String, attachments: List<ChatAttachment>, config: AiProviderConfig,
        webSearchEnabled: Boolean, searchQuery: String, deepThinkingEnabled: Boolean
    ): Flow<ChatStreamEvent>
    fun cancel()
}

/** State and requests live for the application lifetime. This class is used on the main thread. */
internal class ChatWorkspace(
    private val scope: CoroutineScope,
    historyFlow: Flow<List<ChatSession>>,
    private val save: suspend (ChatSession) -> Unit,
    private val setPinned: suspend (Long, Boolean) -> Unit,
    private val remove: suspend (Long) -> Unit,
    private val launchForeground: (Long, Long) -> Boolean,
    private val newRequest: () -> ChatRequest
) {
    private data class Running(val token: Long, val request: ChatRequest, val job: Job, val flush: () -> Unit)
    private val requests = mutableMapOf<Long, Running>()
    private var lensVisible = false
    private var savingLens: Long? = null
    var lensWindowId: Long? = null
        private set

    fun lensWindow(): Long = lensWindowId ?: id().also { id ->
        val old = state.value
        lensWindowId = id
        mutableState.value = old.copy(windows = old.windows + (id to ChatWindow(id, temporary = true, open = false)))
    }

    fun showLensWindow(visible: Boolean) {
        lensVisible = visible
        if (visible) lensWindowId?.let { id ->
            requests[id]?.flush?.invoke()
            change(id) { it.copy(lensUnread = false) }
        }
    }

    fun setLensDraft(id: Long, draft: String) {
        if (id == lensWindowId) change(id) { it.copy(draft = draft) }
    }

    fun setLensAttachments(id: Long, files: List<ChatAttachment>) {
        if (lensWindowId == id) change(id) { it.copy(draftAttachments = files.distinctBy { file -> file.uri }) }
    }

    // Keep the same window and request token, including any response already streaming.
    fun transferLens(id: Long, activate: Boolean): Boolean {
        if (lensWindowId != id || savingLens == id) return false
        requests[id]?.flush?.invoke()
        lensWindowId = null
        lensVisible = false
        change(id) { it.copy(open = true, lensUnread = false) }
        if (activate) select(id)
        return true
    }

    fun endLensWindow(id: Long) {
        if (lensWindowId != id) return
        lensWindowId = null
        lensVisible = false
        close(id)
    }

    suspend fun moveLensToHistory(id: Long): Boolean {
        val window = state.value.windows[id] ?: return false
        if (id != lensWindowId || savingLens != null || window.busy || window.messages.isEmpty()) return false
        savingLens = id
        try {
            save(ChatSession(id(), window.title.ifBlank { "محادثة جديدة" }, window.messages))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return false
        } finally {
            savingLens = null
        }
        endLensWindow(id)
        return true
    }

    fun isRunning(id: Long, token: Long): Boolean = requests[id]?.token == token

    fun backgroundStartFailed(id: Long, token: Long) {
        if (isRunning(id, token)) change(id) { it.copy(backgroundUnavailable = true) }
    }

    fun backgroundTimedOut(id: Long, token: Long) {
        if (isRunning(id, token)) stop(id, reason = "انتهت مهلة العمل في الخلفية.")
    }
    private var nextId = System.currentTimeMillis()
    private fun id() = maxOf(System.currentTimeMillis(), nextId + 1).also { nextId = it }
    private val initialId = id()
    private val mutableState = MutableStateFlow(ChatWorkspaceState(mapOf(initialId to ChatWindow(initialId)), initialId))
    val state = mutableState.asStateFlow()
    val history = historyFlow.stateIn(scope, SharingStarted.Eagerly, emptyList())

    private fun change(id: Long, edit: (ChatWindow) -> ChatWindow) {
        val old = state.value
        val window = old.windows[id] ?: return
        mutableState.value = old.copy(windows = old.windows + (id to edit(window)))
    }

    fun newWindow(temporary: Boolean): Long {
        val old = state.value
        val id = id()
        mutableState.value = ChatWorkspaceState(old.windows + (id to ChatWindow(id, temporary = temporary)), id)
        return id
    }

    fun select(id: Long) {
        if (id == lensWindowId) return
        val old = state.value
        val window = old.windows[id] ?: return
        mutableState.value = old.copy(windows = old.windows + (id to window.copy(open = true)), activeId = id)
    }

    fun open(session: ChatSession) {
        val old = state.value
        val existing = old.windows[session.id]
        val window = existing ?: ChatWindow(session.id, messages = session.messages)
        mutableState.value = ChatWorkspaceState(old.windows + (session.id to window.copy(open = true)), session.id)
    }

    fun close(id: Long) {
        val window = state.value.windows[id] ?: return
        if (window.temporary) {
            stop(id, persist = false)
            discard(id)
        } else {
            change(id) { it.copy(open = false) }
            if (state.value.activeId == id) selectRemainingWindow()
        }
    }

    private fun discard(id: Long) {
        if (state.value.activeId == id) selectRemainingWindow(excluding = id)
        mutableState.value = state.value.copy(windows = state.value.windows - id)
    }

    private fun selectRemainingWindow(excluding: Long? = null) {
        val next = state.value.windows.values.lastOrNull { it.open && it.id != excluding }
        if (next == null) newWindow(false) else select(next.id)
    }

    fun clearActive() {
        val active = state.value.active
        if (!active.busy) discard(active.id)
    }

    fun seedWindow(text: String) {
        val id = newWindow(false)
        change(id) { it.copy(messages = listOf(ChatMessage(this.id(), text, isUser = true))) }
        persistAsync(id)
    }

    fun togglePinned(session: ChatSession) {
        scope.launch { setPinned(session.id, !session.pinned) }
    }

    fun delete(session: ChatSession) {
        stop(session.id, persist = false)
        discard(session.id)
        scope.launch { remove(session.id) }
    }

    private fun snapshot(id: Long): ChatSession? {
        val window = state.value.windows[id] ?: return null
        if (window.temporary || window.messages.isEmpty()) return null
        return ChatSession(id, window.title.ifBlank { "محادثة جديدة" }, window.messages)
    }

    private fun persistAsync(id: Long) {
        val session = snapshot(id) ?: return
        scope.launch(start = CoroutineStart.UNDISPATCHED) { persist(session) }
    }

    private suspend fun persist(session: ChatSession) {
        try {
            save(session)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            change(session.id) { it.copy(error = it.error ?: "تعذر حفظ المحادثة في السجل.") }
        }
    }

    fun send(text: String, attachments: List<ChatAttachment>, config: AiProviderConfig, web: Boolean, deep: Boolean, windowId: Long = state.value.activeId): Long? {
        val window = state.value.windows[windowId] ?: return null
        if (savingLens == windowId || window.busy || (text.isBlank() && attachments.isEmpty())) return null
        if (windowId != lensWindowId && (window.draft.isNotEmpty() || window.draftAttachments.isNotEmpty())) {
            change(windowId) { it.copy(draft = "", draftAttachments = emptyList()) }
        }
        val user = ChatMessage(id(), text, isUser = true, attachments = attachments)
        runRequest(window.id, window.messages + user, attachments, config, web, deep)
        return user.id
    }

    fun regenerate(config: AiProviderConfig, web: Boolean, deep: Boolean, windowId: Long = state.value.activeId) {
        val window = state.value.windows[windowId] ?: return
        if (savingLens == windowId || window.busy) return
        val lastUserIndex = window.messages.indexOfLast { it.isUser }
        if (lastUserIndex < 0) return
        val conversation = window.messages.take(lastUserIndex + 1)
        runRequest(window.id, conversation, conversation.last().attachments, config, web, deep)
    }

    fun continueResponse(config: AiProviderConfig, deep: Boolean, windowId: Long = state.value.activeId) {
        val window = state.value.windows[windowId] ?: return
        if (savingLens == windowId || window.busy) return
        val partial = window.messages.lastOrNull()?.takeIf { !it.isUser && it.responseIncomplete } ?: return
        val answer = partial.chatInputText().takeIf { it.isNotBlank() } ?: return
        val user = window.messages.lastOrNull { it.isUser } ?: return
        runRequest(window.id, window.messages, user.attachments, config, false, deep, answer, partial.id)
    }

    private fun updateResponse(id: Long, responseId: Long, update: (ChatMessage) -> ChatMessage) =
        change(id) { window -> window.copy(messages = window.messages.map { if (it.id == responseId) update(it) else it }) }

    private fun markIncomplete(id: Long, responseId: Long) = change(id) { window ->
        window.copy(messages = window.messages.mapNotNull {
            when {
                it.id != responseId -> it
                it.text.isBlank() && it.reasoning.isBlank() -> null
                else -> it.copy(responseIncomplete = true)
            }
        })
    }

    fun stopActive() = stop(state.value.activeId)

    fun stop(id: Long, persist: Boolean = true, reason: String? = null) {
        val running = requests.remove(id) ?: return
        running.job.cancel()
        running.request.cancel()
        running.flush()
        state.value.windows[id]?.messages?.lastOrNull()?.takeIf { !it.isUser }?.let { markIncomplete(id, it.id) }
        change(id) { it.copy(busy = false, error = reason ?: it.error,
            lensUnread = reason != null && id == lensWindowId && !lensVisible) }
        if (persist) persistAsync(id)
    }

    private fun runRequest(
        id: Long, conversation: List<ChatMessage>, attachments: List<ChatAttachment>,
        activeChatConfig: AiProviderConfig, useWebSearch: Boolean, deepThinking: Boolean,
        continuationFrom: String? = null, continuationSourceId: Long? = null
    ) {
        change(id) { it.copy(messages = conversation, error = null, busy = true, backgroundUnavailable = false, lensUnread = false) }
        persistAsync(id)
        val responseId = continuationSourceId ?: id()
        val originalResponse = continuationSourceId?.let {
            conversation.lastOrNull()?.let { message ->
                ThinkingParser.parse(message.text, message.reasoning, preserveAnswerEdges = true)
            }
        }
        val uiUpdateIntervalNanos = 80_000_000L
        if (continuationSourceId == null) {
            change(id) { it.copy(messages = conversation + ChatMessage(responseId, "", isUser = false)) }
        }
        val request = newRequest()
        val answerStream = StringBuilder()
        val reasoningStream = StringBuilder()

        fun responseSnapshot(streaming: Boolean): Pair<String, String> {
            val answer = answerStream.toString()
            val thought = reasoningStream.toString()
            if (originalResponse == null) return answer to thought
            val next = ThinkingParser.parse(answer, thought, streaming, preserveAnswerEdges = true)
            return mergeChatContinuation(originalResponse.answer, next.answer) to
                listOf(originalResponse.thinking, next.thinking).filter(String::isNotBlank)
                    .distinct().joinToString("\n\n")
        }
        fun flush(streaming: Boolean) {
            if (answerStream.isEmpty() && reasoningStream.isEmpty()) return
            val (text, reasoning) = responseSnapshot(streaming)
            updateResponse(id, responseId) { it.copy(text = text, reasoning = reasoning) }
        }
        val job = scope.launch(start = CoroutineStart.LAZY) {
            var lastUiUpdateNanos = 0L
            var reachedGenerationLimit = false
            var streamEndedUnexpectedly = false
            try {
                val currentSearchQuery = conversation.lastOrNull { it.isUser }?.text.orEmpty()
                val prompt = withContext(Dispatchers.Default) {
                    val currentUserText = conversation.lastOrNull { it.isUser }?.text.orEmpty()
                    val contextMessages = if (attachments.isNotEmpty()) emptyList() else conversation
                        .filterNot { continuationSourceId != null && it.id == continuationSourceId }
                        .takeLast(8)
                    val contextParts = ArrayDeque<String>()
                    var contextLength = 0
                    for (message in contextMessages.asReversed()) {
                        val safeText = message.chatInputText()
                        if (safeText.isBlank()) continue
                        val formatted = if (message.isUser) "المستخدم: $safeText" else "المساعد: $safeText"
                        if (contextLength + formatted.length > 24000) {
                            if (contextParts.isEmpty()) contextParts.addFirst(formatted.takeLast(24000))
                            break
                        }
                        contextParts.addFirst(formatted)
                        contextLength += formatted.length + 2
                    }
                    val context = contextParts.joinToString("\n\n")
                    // Attachment turns exclude unrelated history. A continuation's prior answer is
                    // supplied exactly once as a cutoff reference, after hiding any reasoning block.
                    val basePrompt = if (attachments.isNotEmpty()) currentUserText else context.ifBlank { currentUserText }
                    if (continuationFrom.isNullOrBlank()) basePrompt
                    else buildChatContinuationPrompt(basePrompt, continuationFrom)
                }
                val webSearchEnabled = useWebSearch &&
                    (activeChatConfig.youSearchApiKey.isNotBlank() || activeChatConfig.aiProvider == AiProviderType.GROKCLOUD) &&
                    continuationSourceId == null
                request.stream(
                    prompt,
                    attachments,
                    activeChatConfig,
                    webSearchEnabled,
                    searchQuery = currentSearchQuery,
                    deepThinkingEnabled = deepThinking
                ).collect { event ->
                    when (event) {
                        ChatStreamEvent.LengthLimit -> { reachedGenerationLimit = true; return@collect }
                        ChatStreamEvent.Interrupted -> { streamEndedUnexpectedly = true; return@collect }
                        is ChatStreamEvent.Answer -> answerStream.append(event.text)
                        is ChatStreamEvent.Reasoning -> reasoningStream.append(event.text)
                    }
                    val now = System.nanoTime()
                    if ((id != lensWindowId || lensVisible) && now - lastUiUpdateNanos >= uiUpdateIntervalNanos) {
                        flush(streaming = true)
                        lastUiUpdateNanos = now
                    }
                }
                if (answerStream.isBlank() && reasoningStream.isBlank()) {
                    markIncomplete(id, responseId)
                    change(id) { it.copy(error = if (reachedGenerationLimit)
                        "انتهى حد التوليد قبل وصول نص؛ جرّب تقليل التفكير أو تغيير النموذج." else "أعاد النموذج رداً فارغاً") }
                } else {
                    val (finalText, finalReasoning) = responseSnapshot(streaming = false)
                    val hasAnswer = ThinkingParser.parse(finalText, finalReasoning).answer.isNotBlank()
                    updateResponse(id, responseId) { it.copy(
                        text = finalText, reasoning = finalReasoning,
                        responseIncomplete = hasAnswer && (reachedGenerationLimit || streamEndedUnexpectedly)
                    ) }
                    change(id) { it.copy(error = when {
                        !hasAnswer -> "أعاد النموذج تفكيراً دون إجابة نهائية. يمكنك إعادة التوليد أو تغيير النموذج."
                        reachedGenerationLimit -> "وصل الرد إلى حد التوليد الأقصى؛ يمكنك متابعة الإجابة."
                        streamEndedUnexpectedly -> "انتهى البث دون إشارة اكتمال؛ يمكنك متابعة الرد."
                        else -> null
                    }) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                flush(streaming = false)
                val response = state.value.windows[id]?.messages?.firstOrNull { it.id == responseId }
                markIncomplete(id, responseId)
                change(id) { it.copy(error = if (response?.chatInputText()?.isNotBlank() == true) {
                    "انقطع الاتصال قبل اكتمال الرد؛ يمكنك الضغط على «متابعة الرد». ${error.message.orEmpty()}"
                } else error.message ?: "تعذر تنفيذ طلب الدردشة") }
            } finally {
                if (requests[id]?.request === request) {
                    try {
                        snapshot(id)?.let { persist(it) }
                    } finally {
                        if (requests[id]?.request === request) {
                            requests.remove(id)
                            change(id) { it.copy(busy = false, lensUnread = id == lensWindowId && !lensVisible) }
                        }
                    }
                }
            }
        }
        val token = id()
        requests[id] = Running(token, request, job) { flush(streaming = false) }
        if (!launchForeground(id, token)) backgroundStartFailed(id, token)
        job.start()
    }
}
