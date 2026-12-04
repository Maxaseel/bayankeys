package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppStrings.pick
import com.example.ui.ChatAttachment
import com.example.ui.ChatMessage
import com.example.ui.ChatSession
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    isAr: Boolean,
    messages: List<ChatMessage>,
    sessions: List<ChatSession>,
    isBusy: Boolean,
    errorMessage: String?,
    temporaryChat: Boolean,
    onSend: (String, List<ChatAttachment>) -> Unit,
    onClear: () -> Unit,
    onStartNewChat: (Boolean) -> Unit,
    onOpenSession: (ChatSession) -> Unit,
    onTogglePinSession: (ChatSession) -> Unit,
    onDeleteSession: (ChatSession) -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var draft by remember { mutableStateOf("") }
    var pendingAttachments by remember { mutableStateOf<List<ChatAttachment>>(emptyList()) }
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
                val extension = name.substringAfterLast('.', "").lowercase(Locale.US)
                val extracted = if (mime.startsWith("text/") || extension in setOf("txt", "md", "csv", "json", "xml", "kt", "java")) {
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pick(isAr, "سجل المحادثات", "Chat history"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = androidx.compose.ui.Modifier.padding(8.dp))
                    HistoryAction(pick(isAr, "دردشة جديدة", "New chat"), Icons.Rounded.Add, MaterialTheme.colorScheme.primaryContainer) {
                        onStartNewChat(false)
                        scope.launch { drawerState.close() }
                    }
                    HistoryAction(pick(isAr, "دردشة مؤقتة", "Temporary chat"), Icons.Rounded.Shield, MaterialTheme.colorScheme.secondaryContainer) {
                        onStartNewChat(true)
                        scope.launch { drawerState.close() }
                    }
                    sessions.forEach { session ->
                        Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = { onOpenSession(session); scope.launch { drawerState.close() } },
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = androidx.compose.ui.Modifier.weight(1f)
                            ) {
                                Text(session.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = androidx.compose.ui.Modifier.padding(11.dp))
                            }
                            IconButton(onClick = { onTogglePinSession(session) }) {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = if (session.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteSession(session) }) {
                                Icon(Icons.Rounded.Close, contentDescription = pick(isAr, "حذف", "Delete"))
                            }
                        }
                    }
                    if (sessions.isEmpty()) Text(pick(isAr, "لا توجد محادثات محفوظة بعد", "No saved chats yet"), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(8.dp))
                }
            }
        }
    ) {
        Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Icon(Icons.Rounded.Menu, contentDescription = pick(isAr, "فتح سجل المحادثات", "Open chat history"))
                }
                Column(modifier = androidx.compose.ui.Modifier.weight(1f)) {
                    Text(pick(isAr, "الدردشة", "Chat"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        if (temporaryChat) pick(isAr, "دردشة مؤقتة — لا يتم الحفظ", "Temporary chat — not saved")
                        else pick(isAr, "حفظ تلقائي للمحادثة", "Chat is saved automatically"),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (temporaryChat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onStartNewChat(false) }, enabled = !isBusy) {
                    Icon(Icons.Rounded.Add, contentDescription = pick(isAr, "دردشة جديدة", "New chat"))
                }
                IconButton(onClick = onClear, enabled = messages.isNotEmpty() && !isBusy) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = pick(isAr, "مسح الدردشة الحالية", "Clear current chat"))
                }
            }

            LazyColumn(
                state = listState,
                modifier = androidx.compose.ui.Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Surface(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(top = 30.dp), color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(18.dp)) {
                            Text(pick(isAr, "اكتب سؤالك أو أرفق ملفًا للبدء.", "Write a question or attach a file to begin."), modifier = androidx.compose.ui.Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                items(messages, key = { it.id }) { message -> ChatMessageBubble(message, isAr) }
                if (isBusy) item { LinearProgressIndicator(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(horizontal = 8.dp)) }
                if (!errorMessage.isNullOrBlank()) item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = androidx.compose.ui.Modifier.padding(8.dp)) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(errorMessage, color = MaterialTheme.colorScheme.error, modifier = androidx.compose.ui.Modifier.padding(start = 6.dp))
                    }
                }
            }

            if (pendingAttachments.isNotEmpty()) {
                Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pendingAttachments.forEach { attachment -> AttachmentChip(attachment) { pendingAttachments = pendingAttachments - attachment } }
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !isBusy) { Icon(Icons.Rounded.AttachFile, contentDescription = pick(isAr, "إرفاق ملف", "Attach file")) }
                OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = androidx.compose.ui.Modifier.weight(1f).heightIn(min = 52.dp, max = 130.dp), placeholder = { Text(pick(isAr, "اكتب رسالتك...", "Message...")) }, maxLines = 5, enabled = !isBusy)
                IconButton(onClick = {
                    val text = draft.trim()
                    if (text.isNotBlank() || pendingAttachments.isNotEmpty()) {
                        onSend(text, pendingAttachments)
                        draft = ""
                        pendingAttachments = emptyList()
                    }
                }, enabled = !isBusy && (draft.isNotBlank() || pendingAttachments.isNotEmpty())) { Icon(Icons.Rounded.Send, contentDescription = pick(isAr, "إرسال", "Send")) }
            }
        }
    }
}

@Composable
private fun HistoryAction(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Surface(onClick = onClick, color = color, shape = RoundedCornerShape(12.dp), modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = androidx.compose.ui.Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null)
            Text(title, modifier = androidx.compose.ui.Modifier.padding(start = 8.dp), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ChatMessageBubble(message: ChatMessage, isAr: Boolean) {
    val context = LocalContext.current
    val copyLabel = if (message.isUser) {
        if (isAr) "نسخ رسالتك المرسلة" else "Copy your sent message"
    } else {
        if (isAr) "نسخ الرد كاملًا" else "Copy full reply"
    }
    Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth(), horizontalArrangement = if (message.isUser) Arrangement.Start else Arrangement.End) {
        Surface(modifier = androidx.compose.ui.Modifier.widthIn(max = 360.dp), color = if (message.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = androidx.compose.ui.Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (message.text.isNotBlank()) SelectionContainer { Text(message.text) }
                message.attachments.forEach { AttachmentRow(it) }
                if (message.text.isNotBlank()) {
                    Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText(copyLabel, message.text))
                                android.widget.Toast.makeText(
                                    context,
                                    if (message.isUser) pick(isAr, "تم نسخ رسالتك المرسلة", "Sent message copied")
                                    else pick(isAr, "تم نسخ الرد كاملًا", "Full reply copied"),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = androidx.compose.ui.Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = copyLabel, modifier = androidx.compose.ui.Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentChip(attachment: ChatAttachment, onRemove: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = androidx.compose.ui.Modifier.padding(start = 8.dp)) {
            Icon(if (attachment.isImage) Icons.Rounded.Image else Icons.Rounded.Description, null, modifier = androidx.compose.ui.Modifier.size(16.dp))
            Text(attachment.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp, modifier = androidx.compose.ui.Modifier.widthIn(max = 130.dp).padding(horizontal = 5.dp))
            IconButton(onClick = onRemove, modifier = androidx.compose.ui.Modifier.size(25.dp)) { Icon(Icons.Rounded.Close, "Remove", modifier = androidx.compose.ui.Modifier.size(15.dp)) }
        }
    }
}

@Composable
private fun AttachmentRow(attachment: ChatAttachment) {
    val context = LocalContext.current
    val bitmap = remember(attachment.uri) {
        if (!attachment.isImage) null else runCatching { BitmapFactory.decodeStream(context.contentResolver.openInputStream(attachment.uri))?.asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) Image(bitmap, contentDescription = attachment.name, modifier = androidx.compose.ui.Modifier.size(130.dp), contentScale = ContentScale.Crop)
    else Text("${attachment.name} · ${formatBytes(attachment.sizeBytes)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "${bytes / (1024 * 1024)} MB"
}
