package com.example.ui

import android.net.Uri

/** A message shown in the independent AI chat screen. */
data class ChatMessage(
    val id: Long,
    val text: String,
    val isUser: Boolean,
    val attachments: List<ChatAttachment> = emptyList(),
    val isError: Boolean = false,
    val responseIncomplete: Boolean = false,
    val reasoning: String = ""
)

internal fun ChatMessage.parsedAssistant(streaming: Boolean = false): ParsedAssistantText =
    ThinkingParser.parse(text, reasoning, streaming)

internal fun ChatMessage.chatInputText(): String =
    if (isUser) text else parsedAssistant().answer

data class ChatAttachment(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val extractedText: String? = null
) {
    val isImage: Boolean get() = mimeType.startsWith("image/")
}

data class ChatSession(
    val id: Long,
    val title: String,
    val messages: List<ChatMessage>,
    val pinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
