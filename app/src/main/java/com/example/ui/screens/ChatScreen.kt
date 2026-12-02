package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ChatAttachment
import com.example.ui.ChatMessage
import com.example.ui.ChatSession
import com.example.ui.AppStrings.pick
import java.util.Locale

@Composable
fun ChatScreen(
    isAr: Boolean,
    messages: List<ChatMessage>,
    sessions: List<ChatSession>,
    isBusy: Boolean,
    errorMessage: String?,
    onSend: (String, List<ChatAttachment>) -> Unit,
    onClear: () -> Unit,
    onSave: () -> Unit,
    onOpenSession: (ChatSession) -> Unit,
    onTogglePinSession: (ChatSession) -> Unit,
    onDeleteSession: (ChatSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var pendingAttachments by remember { mutableStateOf<List<ChatAttachment>>(emptyList()) }
    var showHistory by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val added = uris.mapNotNull { uri ->
            runCatching {
                val resolver = context.contentResolver
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
                    val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
                } ?: uri.lastPathSegment ?: "attachment"
                val size = resolver.query(uri, null, null, null, null)?.use { cursor ->
                    val index = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (cursor.moveToFirst() && index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else 0L
                } ?: 0L
                val extracted = if (mime.startsWith("text/") || name.substringAfterLast('.', "").lowercase(Locale.US) in setOf("txt", "md", "csv", "json", "xml", "kt", "java")) {
                    resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(12000) }
                } else null
                ChatAttachment(uri, name, mime, size, extracted)
            }.getOrNull()
        }
        pendingAttachments = (pendingAttachments + added).distinctBy { it.uri }
    }

    LaunchedEffect(messages.size, isBusy) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(pick(isAr, "الدردشة", "Chat"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    pick(isAr, "محادثة مستقلة مع مزود الذكاء الاصطناعي الحالي", "Independent chat with your active AI provider"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onSave, enabled = messages.isNotEmpty() && !isBusy) {
                Icon(Icons.Rounded.Save, contentDescription = pick(isAr, "حفظ المحادثة", "Save chat"))
            }
            IconButton(onClick = { showHistory = !showHistory }) {
                Icon(Icons.Rounded.History, contentDescription = pick(isAr, "سجل المحادثات", "Chat history"))
            }
            IconButton(onClick = onClear, enabled = messages.isNotEmpty() && !isBusy) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = pick(isAr, "مسح المحادثة", "Clear chat"))
            }
        }

        if (showHistory) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp)
            ) {
                if (sessions.isEmpty()) {
                    Text(pick(isAr, "لا توجد محادثات محفوظة بعد", "No saved chats yet"), modifier = Modifier.padding(14.dp))
                } else {
                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        sessions.forEach { session ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    session.title,
                                    modifier = Modifier.weight(1f).padding(8.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = { onTogglePinSession(session) }) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = pick(isAr, if (session.pinned) "إلغاء التثبيت" else "تثبيت", if (session.pinned) "Unpin" else "Pin"), tint = if (session.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteSession(session) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = pick(isAr, "حذف", "Delete"))
                                }
                                Surface(onClick = { onOpenSession(session); showHistory = false }, color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
                                    Text(pick(isAr, "فتح", "Open"), modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 30.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            pick(isAr, "اكتب سؤالك أو أرفق ملفًا للبدء.", "Write a question or attach a file to begin."),
                            modifier = Modifier.padding(18.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(messages, key = { it.id }) { message -> ChatMessageBubble(isAr, message) }
            if (isBusy) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) }
            }
            if (!errorMessage.isNullOrBlank()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(errorMessage, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }

        if (pendingAttachments.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                pendingAttachments.forEach { attachment ->
                    AttachmentChip(attachment, onRemove = { pendingAttachments = pendingAttachments - attachment })
                }
            }
        }

        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !isBusy) {
                Icon(Icons.Rounded.AttachFile, contentDescription = pick(isAr, "إرفاق ملف", "Attach file"))
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f).heightIn(min = 52.dp, max = 130.dp),
                placeholder = { Text(pick(isAr, "اكتب رسالتك...", "Message...")) },
                maxLines = 5,
                enabled = !isBusy
            )
            IconButton(
                onClick = {
                    val text = draft.trim()
                    if (text.isNotBlank() || pendingAttachments.isNotEmpty()) {
                        onSend(text, pendingAttachments)
                        draft = ""
                        pendingAttachments = emptyList()
                    }
                },
                enabled = !isBusy && (draft.isNotBlank() || pendingAttachments.isNotEmpty())
            ) { Icon(Icons.Rounded.Send, contentDescription = pick(isAr, "إرسال", "Send")) }
        }
    }
}

@Composable
private fun ChatMessageBubble(isAr: Boolean, message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 360.dp),
            color = when {
                message.isError -> MaterialTheme.colorScheme.errorContainer
                message.isUser -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            },
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (message.text.isNotBlank()) Text(message.text)
                message.attachments.forEach { AttachmentRow(it) }
            }
        }
    }
}

@Composable
private fun AttachmentChip(attachment: ChatAttachment, onRemove: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp)) {
            Icon(if (attachment.isImage) Icons.Rounded.Image else Icons.Rounded.Description, null, modifier = Modifier.size(16.dp))
            Text(attachment.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp, modifier = Modifier.widthIn(max = 130.dp).padding(horizontal = 5.dp))
            IconButton(onClick = onRemove, modifier = Modifier.size(25.dp)) { Icon(Icons.Rounded.Close, "Remove", modifier = Modifier.size(15.dp)) }
        }
    }
}

@Composable
private fun AttachmentRow(attachment: ChatAttachment) {
    val context = LocalContext.current
    val bitmap = remember(attachment.uri) {
        if (!attachment.isImage) null else runCatching {
            BitmapFactory.decodeStream(context.contentResolver.openInputStream(attachment.uri))?.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap, contentDescription = attachment.name, modifier = Modifier.size(130.dp), contentScale = ContentScale.Crop)
    } else {
        Text("${attachment.name} · ${formatBytes(attachment.sizeBytes)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "${bytes / (1024 * 1024)} MB"
}
