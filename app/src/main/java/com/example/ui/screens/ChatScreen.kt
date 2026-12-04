package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppStrings.pick
import com.example.ui.ChatAttachment
import com.example.ui.ThinkingParser
import com.example.ui.ChatMessage
import com.example.ui.ChatSession
import com.example.ui.FetchedModelsState
import com.example.data.model.AiModelCapabilities
import com.example.data.model.AiModelPricing
import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderType
import java.util.Locale
import com.example.ui.ChatAttachmentTextExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest

@Composable
fun ChatScreen(
    isAr: Boolean,
    messages: List<ChatMessage>,
    sessions: List<ChatSession>,
    activeChatSessionId: Long?,
    isBusy: Boolean,
    errorMessage: String?,
    temporaryChat: Boolean,
    chatAiConfig: AiProviderConfig,
    chatModelsState: FetchedModelsState,
    chatModelPricing: Map<String, AiModelPricing>,
    chatModelCapabilities: Map<String, AiModelCapabilities>,
    onSelectChatAiProvider: (AiProviderType) -> Unit,
    onSelectChatAiModel: (String) -> Unit,
    onSaveChatAiCredentials: (String, String?) -> Unit,
    onFetchChatModels: () -> Unit,
    onSend: (String, List<ChatAttachment>) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerate: () -> Unit,
    onContinueResponse: () -> Unit,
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
    var showModelDialog by remember { mutableStateOf(false) }
    var drawerSearch by remember { mutableStateOf("") }
    var showDrawerOptions by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    var wasNearBottom by remember { mutableStateOf(true) }
    suspend fun animateToLatestMessage() {
        val lastIndex = listState.layoutInfo.totalItemsCount - 1
        if (lastIndex < 0) return
        listState.animateScrollToItem(lastIndex)
        val layout = listState.layoutInfo
        val lastItem = layout.visibleItemsInfo.lastOrNull { it.index == lastIndex }
        val remaining = lastItem?.let { (it.offset + it.size - layout.viewportEndOffset).coerceAtLeast(0) } ?: 0
        if (remaining > 0) listState.animateScrollBy(remaining.toFloat())
    }
    val scrollToLatestMessage: () -> Unit = {
        scope.launch {
            delay(220)
            animateToLatestMessage()
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scope.launch {
            val added = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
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
                        val isPdf = mime.equals("application/pdf", ignoreCase = true) || extension == "pdf"
                        val isText = mime.startsWith("text/") || extension in setOf("txt", "md", "csv", "json", "xml", "kt", "java")
                        val extracted = when {
                            isPdf -> ChatAttachmentTextExtractor.extractPdf(context, uri, size)
                            isText -> resolver.openInputStream(uri)?.use(ChatAttachmentTextExtractor::readUtf8)
                                ?: "[تنبيه: تعذرت قراءة محتوى الملف النصي.]"
                            else -> null
                        }
                        ChatAttachment(uri, name, mime, size, extracted)
                    }.getOrNull()
                }
            }
            pendingAttachments = (pendingAttachments + added).distinctBy { it.uri }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val total = layout.totalItemsCount
            val lastItem = layout.visibleItemsInfo.lastOrNull { it.index == total - 1 }
            total == 0 || (lastItem != null && lastItem.offset + lastItem.size <= layout.viewportEndOffset + 96)
        }.collect { nearBottom -> wasNearBottom = nearBottom }
    }
    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty() && wasNearBottom) {
            animateToLatestMessage()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth().fillMaxSize()
                        .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(pick(isAr, "سجل المحادثات", "Chat history"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = androidx.compose.ui.Modifier.weight(1f))
                        Box {
                            IconButton(onClick = { showDrawerOptions = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = pick(isAr, "خيارات السجل", "History options"))
                            }
                            DropdownMenu(expanded = showDrawerOptions, onDismissRequest = { showDrawerOptions = false }) {
                                DropdownMenuItem(
                                    text = { Text(pick(isAr, "مسح المحادثة الحالية", "Clear current chat")) },
                                    leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                                    enabled = messages.isNotEmpty() && !isBusy,
                                    onClick = { showDrawerOptions = false; onClear(); scope.launch { drawerState.close() } }
                                )
                            }
                        }
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(Icons.Rounded.Close, contentDescription = pick(isAr, "إغلاق", "Close"))
                        }
                    }
                    Surface(
                        onClick = { onStartNewChat(false); scope.launch { drawerState.close() } },
                        enabled = !isBusy, color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp), modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(pick(isAr, "دردشة جديدة", "New chat"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Surface(
                        onClick = { onStartNewChat(true); scope.launch { drawerState.close() } },
                        enabled = !isBusy, color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp), modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.size(19.dp))
                            Column {
                                Text(pick(isAr, "دردشة مؤقتة", "Temporary chat"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(pick(isAr, "لا تُحفظ في سجل المحادثات", "Not saved to history"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = drawerSearch, onValueChange = { drawerSearch = it },
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth(), singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text(pick(isAr, "البحث في المحادثات", "Search chats")) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (drawerSearch.isNotEmpty()) ({ IconButton(onClick = { drawerSearch = "" }) { Icon(Icons.Rounded.Close, contentDescription = pick(isAr, "مسح البحث", "Clear search")) } }) else null
                    )
                    val visibleSessions = sessions.filter { it.title.contains(drawerSearch.trim(), ignoreCase = true) }
                    val pinnedSessions = visibleSessions.filter { it.pinned }
                    val otherSessions = visibleSessions.filterNot { it.pinned }
                    if (pinnedSessions.isNotEmpty()) {
                        Text(pick(isAr, "المثبتة", "Pinned"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(top = 2.dp))
                        pinnedSessions.forEach { session ->
                            HistorySessionItem(session, session.id == activeChatSessionId, isAr,
                                onOpen = { onOpenSession(session); scope.launch { drawerState.close() } },
                                onTogglePin = { onTogglePinSession(session) }, onDelete = { onDeleteSession(session) })
                        }
                    }
                    if (otherSessions.isNotEmpty()) {
                        Text(pick(isAr, "الأخيرة", "Recent"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(top = 2.dp))
                        otherSessions.forEach { session ->
                            HistorySessionItem(session, session.id == activeChatSessionId, isAr,
                                onOpen = { onOpenSession(session); scope.launch { drawerState.close() } },
                                onTogglePin = { onTogglePinSession(session) }, onDelete = { onDeleteSession(session) })
                        }
                    }
                    if (visibleSessions.isEmpty()) {
                        Text(
                            pick(isAr, if (sessions.isEmpty()) "لا توجد محادثات محفوظة بعد" else "لا توجد نتائج مطابقة", if (sessions.isEmpty()) "No saved chats yet" else "No matching chats"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }
    ) {
        Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Row(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Icon(Icons.Rounded.Menu, contentDescription = pick(isAr, "سجل المحادثات", "Chat history"))
                }
                Surface(
                    onClick = { showModelDialog = true },
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = androidx.compose.ui.Modifier.weight(1f)
                ) {
                    Row(modifier = androidx.compose.ui.Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = androidx.compose.ui.Modifier.size(18.dp))
                        Spacer(androidx.compose.ui.Modifier.width(9.dp))
                        Column(modifier = androidx.compose.ui.Modifier.weight(1f)) {
                            Text(chatAiConfig.aiModel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(chatAiConfig.activeDisplayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Icon(Icons.Rounded.ArrowDropDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { onStartNewChat(false) }, enabled = !isBusy) {
                    Icon(Icons.Rounded.Add, contentDescription = pick(isAr, "محادثة جديدة", "New chat"))
                }
            }
            if (temporaryChat) {
                Text(pick(isAr, "محادثة مؤقتة · لن يتم حفظها", "Temporary chat · not saved"), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, modifier = androidx.compose.ui.Modifier.align(Alignment.CenterHorizontally).padding(bottom = 4.dp))
            }
            if (showModelDialog) {
                ChatModelPickerDialog(
                    isAr = isAr, config = chatAiConfig, modelsState = chatModelsState,
                    pricing = chatModelPricing, capabilities = chatModelCapabilities,
                    onProviderSelected = onSelectChatAiProvider,
                    onModelSelected = { onSelectChatAiModel(it); showModelDialog = false },
                    onSaveCredentials = onSaveChatAiCredentials, onFetchModels = onFetchChatModels,
                    onDismiss = { showModelDialog = false }
                )
            }
            Box(modifier = androidx.compose.ui.Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Column(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(top = 34.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = androidx.compose.ui.Modifier.size(64.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = androidx.compose.ui.Modifier.size(30.dp)) }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(pick(isAr, "مرحباً، كيف أساعدك؟", "Hello, how can I help?"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                    Text(pick(isAr, "اسأل، اكتب، أو أرفق ملفاً لنبدأ معاً.", "Ask, create, or attach a file to get started."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                                }
                                val suggestions = if (isAr) listOf("لخّص لي فكرة معقدة", "اكتب رسالة احترافية", "اقترح أفكاراً جديدة", "اشرح هذا الكود") else listOf("Explain a complex idea", "Write a polished email", "Help me brainstorm", "Explain this code")
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                                    suggestions.chunked(2).forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                                            row.forEach { suggestion ->
                                                Surface(onClick = { onSend(suggestion, emptyList()) }, color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(18.dp), modifier = androidx.compose.ui.Modifier.weight(1f)) {
                                                    Text(suggestion, modifier = androidx.compose.ui.Modifier.padding(horizontal = 12.dp, vertical = 13.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                                }
                                            }
                                            if (row.size == 1) Spacer(androidx.compose.ui.Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(messages, key = { it.id }) { message -> ChatMessageBubble(
                        message = message, isAr = isAr, onRegenerate = onRegenerate,
                        onEdit = { draft = message.text }, isLastAssistant = !message.isUser && message.id == messages.lastOrNull()?.id,
                        onContinue = onContinueResponse, canContinue = !isBusy
                    ) }
                    if (isBusy) item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = androidx.compose.ui.Modifier.padding(vertical = 8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = androidx.compose.ui.Modifier.size(18.dp))
                            Text(pick(isAr, "يكتب الآن…", "Thinking…"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            LinearProgressIndicator(modifier = androidx.compose.ui.Modifier.weight(1f))
                        }
                    }
                    if (!errorMessage.isNullOrBlank()) item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = androidx.compose.ui.Modifier.padding(8.dp)) {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                            Text(errorMessage, color = MaterialTheme.colorScheme.error, modifier = androidx.compose.ui.Modifier.padding(start = 6.dp))
                        }
                    }
                }
                AnimatedVisibility(
                    visible = !wasNearBottom && listState.layoutInfo.totalItemsCount > 0,
                    modifier = androidx.compose.ui.Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                ) {
                    Surface(
                        onClick = { scrollToLatestMessage() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 4.dp
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = pick(isAr, "الانتقال إلى أحدث رسالة", "Scroll to latest message"), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = androidx.compose.ui.Modifier.padding(7.dp).size(25.dp))
                    }
                }
            }
            if (pendingAttachments.isNotEmpty()) {
                Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    pendingAttachments.forEach { attachment -> AttachmentChip(attachment, isAr) { pendingAttachments = pendingAttachments - attachment } }
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(28.dp),
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp, top = 4.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
            ) {
                Column(modifier = androidx.compose.ui.Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) {
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it },
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth().heightIn(min = 44.dp, max = 140.dp)
                            .onFocusChanged { focus ->
                                if (focus.isFocused) scrollToLatestMessage()
                            },
                        placeholder = { Text(pick(isAr, "اكتب رسالتك…", "Message Bayan…")) },
                        maxLines = 6, enabled = !isBusy,
                        shape = RoundedCornerShape(18.dp)
                    )
                    Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !isBusy) { Icon(Icons.Rounded.AttachFile, pick(isAr, "إرفاق ملف أو صورة", "Attach file or image")) }
                        Spacer(androidx.compose.ui.Modifier.weight(1f))
                        if (isBusy) {
                            IconButton(onClick = onStopGeneration) {
                                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = CircleShape) { Icon(Icons.Rounded.Stop, pick(isAr, "إيقاف التوليد", "Stop generating"), tint = MaterialTheme.colorScheme.onErrorContainer, modifier = androidx.compose.ui.Modifier.padding(9.dp).size(21.dp)) }
                            }
                        } else {
                            IconButton(onClick = {
                                val text = draft.trim()
                                if (text.isNotBlank() || pendingAttachments.isNotEmpty()) {
                                    onSend(text, pendingAttachments); draft = ""; pendingAttachments = emptyList()
                                }
                            }, enabled = draft.isNotBlank() || pendingAttachments.isNotEmpty()) {
                                Surface(color = if (draft.isNotBlank() || pendingAttachments.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                                    Icon(Icons.Rounded.Send, pick(isAr, "إرسال", "Send"), tint = if (draft.isNotBlank() || pendingAttachments.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(10.dp).size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatModelPickerDialog(
    isAr: Boolean,
    config: AiProviderConfig,
    modelsState: FetchedModelsState,
    pricing: Map<String, AiModelPricing>,
    capabilities: Map<String, AiModelCapabilities>,
    onProviderSelected: (AiProviderType) -> Unit,
    onModelSelected: (String) -> Unit,
    onSaveCredentials: (String, String?) -> Unit,
    onFetchModels: () -> Unit,
    onDismiss: () -> Unit
) {
    var providerMenu by remember { mutableStateOf(false) }
    var query by remember(config.aiProvider) { mutableStateOf("") }
    var apiKey by remember(config.aiProvider) { mutableStateOf(config.aiApiKey) }
    var customBaseUrl by remember(config.aiProvider) { mutableStateOf(config.aiCustomBaseUrl) }
    val context = LocalContext.current
    val logoImageLoader = remember(context) { ImageLoader.Builder(context).components { add(SvgDecoder.Factory()) }.build() }
    val fetchedModels = (modelsState as? FetchedModelsState.Success)?.models.orEmpty()
    val models = (config.aiProvider.suggestedModels + fetchedModels + config.aiModel)
        .distinct()
        .filter { it.contains(query.trim(), ignoreCase = true) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = androidx.compose.ui.Modifier.fillMaxWidth().heightIn(max = 760.dp).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(pick(isAr, "النماذج المتاحة", "Available models"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = androidx.compose.ui.Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, pick(isAr, "إغلاق", "Close")) }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                placeholder = { Text(pick(isAr, "أدخل اسم النموذج للتصفية", "Enter a model name to filter")) },
                shape = RoundedCornerShape(18.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pick(isAr, "المزوّد", "Provider"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.layout.Box {
                    TextButton(onClick = { providerMenu = true }) { Text(if (isAr) config.aiProvider.displayNameAr else config.aiProvider.displayNameEn) }
                    DropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                        AiProviderType.entries.forEach { provider ->
                            DropdownMenuItem(text = { Text(if (isAr) provider.displayNameAr else provider.displayNameEn) }, onClick = { providerMenu = false; onProviderSelected(provider) })
                        }
                    }
                }
                Spacer(androidx.compose.ui.Modifier.weight(1f))
                Text("${models.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (config.aiProvider.requiresApiKey) {
                OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, modifier = androidx.compose.ui.Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), label = { Text(pick(isAr, "مفتاح API الخاص بالدردشة", "Chat API key")) })
            }
            if (config.aiProvider == AiProviderType.CUSTOM) {
                OutlinedTextField(value = customBaseUrl, onValueChange = { customBaseUrl = it }, modifier = androidx.compose.ui.Modifier.fillMaxWidth(), singleLine = true, label = { Text(pick(isAr, "عنوان API المخصص", "Custom API URL")) })
            }
            Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onSaveCredentials(apiKey, customBaseUrl.takeIf { config.aiProvider == AiProviderType.CUSTOM }) }) {
                    Text(pick(isAr, "حفظ بيانات المزود", "Save provider settings"))
                }
                Spacer(androidx.compose.ui.Modifier.weight(1f))
                Button(onClick = onFetchModels, enabled = modelsState !is FetchedModelsState.Loading) {
                    Text(if (modelsState is FetchedModelsState.Loading) pick(isAr, "جارٍ الجلب…", "Loading…") else pick(isAr, "جلب النماذج", "Fetch models"))
                }
            }
            when (val state = modelsState) {
                is FetchedModelsState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                is FetchedModelsState.Info -> Text(state.message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                else -> Unit
            }
            if (models.isEmpty()) {
                Text(pick(isAr, "لا توجد نماذج مطابقة. جرّب جلب النماذج أو تغيير البحث.", "No matching models. Fetch models or adjust your search."), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(vertical = 18.dp))
            }
            models.forEach { model ->
                val modelCaps = effectiveCapabilities(model, capabilities[model] ?: AiModelCapabilities())
                ModelItemCard(
                    model = model,
                    provider = config.aiProvider,
                    customName = config.activeCustomProviderName,
                    logoImageLoader = logoImageLoader,
                    isSelected = model == config.aiModel,
                    capabilities = modelCaps,
                    pricing = pricing[model] ?: AiModelPricing(),
                    isAr = isAr,
                    onClick = { onModelSelected(model) }
                )
            }
            Text(
                pick(isAr, "الأسعار مرجعية من Models.dev لكل مليون رمز وقد تختلف عن تسعير المزوّد. الشارات مستنتجة من بيانات الكتالوج أو اسم النموذج عند غيابها.", "Models.dev prices are indicative per 1M tokens and may differ from provider billing. Capability badges use catalog metadata or cautious name-based inference."),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = androidx.compose.ui.Modifier.padding(bottom = 20.dp)
            )
        }
    }
}

private fun effectiveCapabilities(model: String, api: AiModelCapabilities): AiModelCapabilities {
    if (api.metadataAvailable) return api
    val id = model.lowercase(Locale.ROOT)
    val input = buildList {
        add("text")
        if (listOf("vision", "-vl", "/vl", "image", "gemini", "gpt-4o", "4.1").any(id::contains)) add("image")
        if (listOf("audio", "whisper", "speech").any(id::contains)) add("audio")
        if ("video" in id) add("video")
    }
    val isReasoning = listOf("thinking", "reasoner", "deepseek-r", "-r1", "o1", "o3", "o4").any(id::contains)
    val supportsTools = listOf("gpt", "gemini", "claude", "qwen", "llama", "mistral").any(id::contains)
    return AiModelCapabilities(
        inputModalities = input,
        outputModalities = if ("audio" in id && ("tts" in id || "speech" in id)) listOf("text", "audio") else listOf("text"),
        reasoning = isReasoning,
        toolCalling = supportsTools,
        metadataAvailable = true
    )
}

@Composable
private fun ModelItemCard(
    model: String,
    provider: AiProviderType,
    customName: String?,
    logoImageLoader: ImageLoader,
    isSelected: Boolean,
    capabilities: AiModelCapabilities,
    pricing: AiModelPricing,
    isAr: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = if (isSelected) 2.dp else 0.dp,
        modifier = androidx.compose.ui.Modifier.fillMaxWidth().border(1.dp, if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
    ) {
        Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // In RTL this leading provider/model marker appears on the right edge.
            ModelBrandMark(model, provider, customName)
            Column(modifier = androidx.compose.ui.Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(model, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, softWrap = true)
                ModelCapabilitiesRow(capabilities, model, isAr)
                ModelPriceBadge(pricing, isAr, showPrice = false)
            }
            Icon(
                if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                contentDescription = if (isSelected) pick(isAr, "النموذج المحدد", "Selected model") else pick(isAr, "اختيار النموذج", "Select model"),
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = androidx.compose.ui.Modifier.size(27.dp)
            )
        }
    }
}

@Composable
private fun ModelBrandMark(model: String, provider: AiProviderType, customName: String?) {
    val identity = "$model ${customName.orEmpty()} ${provider.id} ${provider.displayNameEn}"
        .lowercase(Locale.ROOT)
    val brand = when {
        "deepseek" in identity -> "deepseek"
        "mistral" in identity -> "mistral"
        "qwen" in identity -> "qwen"
        "gemma" in identity -> "gemma"
        "llama" in identity -> "llama"
        "koboldcpp" in identity || "kobold" in identity -> "koboldcpp"
        "claude" in identity || "anthropic" in identity -> "claude"
        "gemini" in identity -> "gemini"
        "gpt" in identity || "openai" in identity -> "openai"
        else -> null
    }
    val mark = when (brand) {
        "deepseek" -> "DS"
        "mistral" -> "Mi"
        "qwen" -> "Qw"
        "gemma" -> "Ge"
        "gemini" -> "G"
        "llama" -> "LL"
        "koboldcpp" -> "K"
        "claude" -> "Cl"
        "openai" -> "OA"
        else -> null
    }
    val color = when (brand) {
        "deepseek" -> Color(0xFF4388D6)
        "mistral" -> Color(0xFFEA6B45)
        "qwen" -> Color(0xFF6B5CE7)
        "gemma", "gemini" -> Color(0xFF4B8B67)
        "llama" -> Color(0xFF3977B8)
        "koboldcpp" -> Color(0xFFD07833)
        "claude" -> Color(0xFFBD7547)
        "openai" -> Color(0xFF24856B)
        else -> MaterialTheme.colorScheme.tertiary
    }
    Surface(shape = RoundedCornerShape(15.dp), color = color.copy(alpha = 0.18f), modifier = androidx.compose.ui.Modifier.size(48.dp)) {
        Box(contentAlignment = Alignment.Center) {
            if (mark != null) {
                Text(mark, color = color, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI model", tint = color, modifier = androidx.compose.ui.Modifier.size(25.dp))
            }
        }
    }
}

@Composable
private fun ModelCapabilitiesRow(capabilities: AiModelCapabilities, model: String, isAr: Boolean) {
    val inputs = capabilities.inputModalities.ifEmpty { listOf("text") }
    val inputLabel = buildString {
        append(if (inputs.any { it.equals("text", true) }) "T" else inputs.firstOrNull()?.take(3)?.uppercase() ?: "?")
        if (inputs.any { it.startsWith("image", true) }) append(" + Image")
        if (inputs.any { it.startsWith("audio", true) }) append(" + Audio")
        if (inputs.any { it.startsWith("video", true) }) append(" + Video")
    }
    val outputLabel = if (capabilities.outputModalities.any { it.startsWith("audio", true) }) "T → T + Audio" else "$inputLabel → T"
    Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        CapabilityTag(Icons.Rounded.ChatBubbleOutline, pick(isAr, "محادثة", "Chat"), 0xFF3975D5)
        CapabilityTag(Icons.Rounded.TextFields, outputLabel, 0xFF258653)
        if (capabilities.toolCalling == true) CapabilityTag(Icons.Rounded.Build, pick(isAr, "أدوات", "Tools"), 0xFFD07B2E)
        if (capabilities.reasoning == true) CapabilityTag(Icons.Rounded.Psychology, pick(isAr, "تفكير", "Reasoning"), 0xFF4354A6)
    }
}

@Composable
private fun ProviderLogo(provider: AiProviderType, customName: String?, imageLoader: ImageLoader, size: androidx.compose.ui.unit.Dp) {
    val context = LocalContext.current
    val logoId = when (provider) {
        AiProviderType.GEMINI -> "google"
        else -> provider.id
    }
    val request = remember(logoId) {
        ImageRequest.Builder(context).data("https://models.dev/logos/$logoId.svg").crossfade(true).build()
    }
    Surface(shape = RoundedCornerShape(17.dp), color = MaterialTheme.colorScheme.tertiaryContainer, modifier = androidx.compose.ui.Modifier.size(size)) {
        Box(contentAlignment = Alignment.Center) {
            Text((customName ?: provider.displayNameEn).take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
            AsyncImage(
                model = request,
                imageLoader = imageLoader,
                contentDescription = "$logoId provider logo",
                contentScale = ContentScale.Fit,
                modifier = androidx.compose.ui.Modifier.padding(12.dp).fillMaxSize()
            )
        }
    }
}

@Composable
private fun ModelCapabilityBadges(capabilities: AiModelCapabilities, isAr: Boolean) {
    if (!capabilities.metadataAvailable) return
    val hasKnownCapability = capabilities.supportsText || capabilities.reasoning != null || capabilities.supportsImages ||
        capabilities.supportsAudio || capabilities.supportsVideo || capabilities.supportsFiles || capabilities.toolCalling != null
    if (!hasKnownCapability) return
    Row(modifier = androidx.compose.ui.Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        if (capabilities.supportsText) CapabilityTag(Icons.Rounded.ChatBubbleOutline, pick(isAr, "محادثة", "Chat"), 0xFF2563EB)
        if (capabilities.reasoning == true) CapabilityTag(Icons.Rounded.Psychology, pick(isAr, "تفكير", "Reasoning"), 0xFF7356C8)
        if (capabilities.supportsImages) CapabilityTag(Icons.Rounded.Image, pick(isAr, "صور", "Vision"), 0xFF11834A)
        if (capabilities.supportsAudio) CapabilityTag(Icons.Rounded.GraphicEq, pick(isAr, "صوت", "Audio"), 0xFFCC7B21)
        if (capabilities.supportsVideo) CapabilityTag(Icons.Rounded.Movie, pick(isAr, "فيديو", "Video"), 0xFFD84E77)
        if (capabilities.supportsFiles) CapabilityTag(Icons.Rounded.AttachFile, pick(isAr, "ملفات", "Files"), 0xFF448A8A)
        if (capabilities.toolCalling == true) CapabilityTag(Icons.Rounded.Build, pick(isAr, "أدوات", "Tools"), 0xFF64748B)
    }
}

@Composable
private fun CapabilityTag(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, argb: Long) {
    val color = androidx.compose.ui.graphics.Color(argb)
    Surface(color = color.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
        Row(
            modifier = androidx.compose.ui.Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = androidx.compose.ui.Modifier.size(15.dp))
            Text(label, color = color, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ModelPriceBadge(pricing: AiModelPricing, isAr: Boolean, showPrice: Boolean = true) {
    val status = pricing.status
    if (status == AiModelPricing.Status.UNKNOWN) return
    val (label, tint, icon) = when (status) {
        AiModelPricing.Status.FREE -> Triple(pick(isAr, "مجاني*", "Free*"), androidx.compose.ui.graphics.Color(0xFF168B62), Icons.Rounded.CheckCircle)
        AiModelPricing.Status.PAID -> Triple(pick(isAr, "مدفوع", "Paid"), androidx.compose.ui.graphics.Color(0xFFD58A12), Icons.Rounded.Paid)
        AiModelPricing.Status.UNKNOWN -> return
    }
    Surface(color = tint.copy(alpha = 0.12f), shape = RoundedCornerShape(99.dp)) {
        Row(
            modifier = androidx.compose.ui.Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = androidx.compose.ui.Modifier.size(12.dp))
            Text(label, color = tint, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, maxLines = 1)
            if (showPrice && status == AiModelPricing.Status.PAID && pricing.displayPrice().isNotBlank()) {
                Text(pricing.displayPrice(), color = tint, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun HistorySessionItem(
    session: ChatSession,
    selected: Boolean,
    isAr: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember(session.id) { mutableStateOf(false) }
    Surface(
        onClick = onOpen,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp), modifier = androidx.compose.ui.Modifier.fillMaxWidth()
    ) {
        Row(modifier = androidx.compose.ui.Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = androidx.compose.ui.Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(session.title.ifBlank { pick(isAr, "محادثة جديدة", "New chat") }, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface)
                if (selected) Text(pick(isAr, "المحادثة الحالية", "Current chat"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f))
            }
            if (session.pinned) Icon(Icons.Rounded.PushPin, contentDescription = pick(isAr, "مثبتة", "Pinned"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.size(17.dp))
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = pick(isAr, "خيارات المحادثة", "Conversation options"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(pick(isAr, if (session.pinned) "إلغاء التثبيت" else "تثبيت", if (session.pinned) "Unpin" else "Pin")) },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                        onClick = { menuExpanded = false; onTogglePin() }
                    )
                    DropdownMenuItem(
                        text = { Text(pick(isAr, "حذف المحادثة", "Delete chat")) },
                        leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isAr: Boolean,
    onRegenerate: () -> Unit,
    onEdit: () -> Unit,
    isLastAssistant: Boolean,
    onContinue: () -> Unit,
    canContinue: Boolean
) {
    var thoughtExpanded by remember(message.id) { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val copyText: (String) -> Unit = { value -> clipboard?.setPrimaryClip(ClipData.newPlainText("Bayan", value)) }
    if (message.isUser) {
        Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(modifier = androidx.compose.ui.Modifier.widthIn(max = 340.dp), color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 6.dp)) {
                Column(modifier = androidx.compose.ui.Modifier.padding(horizontal = 15.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (message.text.isNotBlank()) SelectionContainer { Text(message.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer) }
                    message.attachments.forEach { AttachmentRow(it, isAr) }
                }
            }
        }
    } else {
        Column(modifier = androidx.compose.ui.Modifier.fillMaxWidth().animateContentSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = androidx.compose.ui.Modifier.size(28.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = androidx.compose.ui.Modifier.size(16.dp)) }
                }
                Text("Bayan · AI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Supports tagged and plain-text reasoning labels during live generation.
            val parsedText = remember(message.text) { ThinkingParser.parse(message.text) }
            val thought = parsedText.thinking
            val body = parsedText.answer
            if (!thought.isNullOrBlank()) {
                Surface(onClick = { thoughtExpanded = !thoughtExpanded }, color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Psychology, null, tint = MaterialTheme.colorScheme.primary, modifier = androidx.compose.ui.Modifier.size(17.dp))
                            Text(pick(isAr, "التفكير", "Reasoning"), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                            Text(if (thoughtExpanded) "−" else "+", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AnimatedVisibility(visible = thoughtExpanded) {
                            Column(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                Text(thought, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = { copyText(thought) }, modifier = androidx.compose.ui.Modifier.align(Alignment.End)) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = androidx.compose.ui.Modifier.size(15.dp))
                                    Text(pick(isAr, "نسخ التفكير", "Copy reasoning"), modifier = androidx.compose.ui.Modifier.padding(start = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
            MarkdownContent(body, isAr, copyText)
            message.attachments.forEach { AttachmentRow(it, isAr) }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { copyText(body.trim()) }, modifier = androidx.compose.ui.Modifier.size(38.dp)) { Icon(Icons.Rounded.ContentCopy, pick(isAr, "نسخ الرد", "Copy response"), modifier = androidx.compose.ui.Modifier.size(18.dp)) }
                if (message.responseIncomplete && isLastAssistant) {
                    TextButton(onClick = onContinue, enabled = canContinue) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = androidx.compose.ui.Modifier.size(17.dp))
                        Text(pick(isAr, "متابعة الرد", "Continue response"), modifier = androidx.compose.ui.Modifier.padding(start = 5.dp))
                    }
                }
                if (isLastAssistant) IconButton(onClick = onRegenerate, modifier = androidx.compose.ui.Modifier.size(38.dp)) { Icon(Icons.Rounded.Refresh, pick(isAr, "إعادة التوليد", "Regenerate"), modifier = androidx.compose.ui.Modifier.size(19.dp)) }
                IconButton(onClick = onEdit, modifier = androidx.compose.ui.Modifier.size(38.dp)) { Icon(Icons.Rounded.Edit, pick(isAr, "تعديل النص", "Edit text"), modifier = androidx.compose.ui.Modifier.size(18.dp)) }
                IconButton(onClick = {
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, body.trim()) }
                    context.startActivity(android.content.Intent.createChooser(intent, pick(isAr, "مشاركة الرد", "Share response")))
                }, modifier = androidx.compose.ui.Modifier.size(38.dp)) { Icon(Icons.Rounded.Share, pick(isAr, "مشاركة", "Share"), modifier = androidx.compose.ui.Modifier.size(18.dp)) }
            }
        }
    }
}

@Composable
private fun MarkdownContent(markdown: String, isAr: Boolean, onCopy: (String) -> Unit) {
    val parts = remember(markdown) { Regex("""```([\w+-]*)\s*\n([\s\S]*?)```""").findAll(markdown).toList() }
    if (parts.isEmpty()) {
        SelectionContainer { MarkdownLines(markdown, isAr) }
        return
    }
    var cursor = 0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parts.forEach { block ->
            if (block.range.first > cursor) SelectionContainer { MarkdownLines(markdown.substring(cursor, block.range.first).trim(), isAr) }
            val language = block.groupValues[1].ifBlank { "code" }
            val code = block.groupValues[2].trimEnd()
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(14.dp), modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                Column {
                    Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(language, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(androidx.compose.ui.Modifier.weight(1f))
                        IconButton(onClick = { onCopy(code) }, modifier = androidx.compose.ui.Modifier.size(28.dp)) { Icon(Icons.Rounded.ContentCopy, pick(isAr, "نسخ الكود", "Copy code"), modifier = androidx.compose.ui.Modifier.size(15.dp)) }
                    }
                    SelectionContainer { Text(highlightCode(code), modifier = androidx.compose.ui.Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(12.dp), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, lineHeight = 19.sp) }
                }
            }
            cursor = block.range.last + 1
        }
        if (cursor < markdown.length) SelectionContainer { MarkdownLines(markdown.substring(cursor).trim(), isAr) }
    }
}

@Composable
private fun MarkdownLines(text: String, isAr: Boolean) {
    val lines = text.lines()
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        var index = 0
        while (index < lines.size) {
            val line = lines[index].trimEnd()
            when {
                line.isBlank() -> { Spacer(androidx.compose.ui.Modifier.height(2.dp)); index++ }
                line.startsWith("|") -> {
                    val tableLines = mutableListOf<String>()
                    while (index < lines.size && lines[index].trimStart().startsWith("|")) {
                        tableLines += lines[index].trim()
                        index++
                    }
                    val rows = tableLines.filterNot { it.replace("|", "").replace(":", "").replace("-", "").isBlank() }
                        .map { row -> row.trim('|').split('|').map(String::trim) }
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(10.dp), modifier = androidx.compose.ui.Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        Column(modifier = androidx.compose.ui.Modifier.padding(6.dp)) {
                            rows.forEachIndexed { rowIndex, cells ->
                                Row {
                                    cells.forEach { cell ->
                                        Text(
                                            inlineMarkdown(cell),
                                            modifier = androidx.compose.ui.Modifier.width(144.dp)
                                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                                .padding(horizontal = 8.dp, vertical = 7.dp),
                                            style = if (rowIndex == 0) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
                                            fontWeight = if (rowIndex == 0) FontWeight.Bold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                line.startsWith("### ") -> { Text(line.removePrefix("### "), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); index++ }
                line.startsWith("## ") -> { Text(line.removePrefix("## "), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); index++ }
                line.startsWith("# ") -> { Text(line.removePrefix("# "), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); index++ }
                line.startsWith("- ") || line.startsWith("* ") || Regex("^\\d+\\. ").containsMatchIn(line) -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(if (line.startsWith("-") || line.startsWith("*")) "•" else line.substringBefore(" "), color = MaterialTheme.colorScheme.primary); Text(inlineMarkdown(line.substringAfter(" ")), modifier = androidx.compose.ui.Modifier.weight(1f)) }
                    index++
                }
                line.startsWith("> ") -> { Text(line.removePrefix("> "), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(start = 10.dp).border(width = 2.dp, color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(2.dp)).padding(start = 8.dp)); index++ }
                else -> { Text(inlineMarkdown(line), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, lineHeight = 25.sp); index++ }
            }
        }
    }
}

private fun inlineMarkdown(source: String): AnnotatedString = buildAnnotatedString {
    val regex = Regex("""(\*\*.+?\*\*|`[^`]+`|\*[^*]+\*)""")
    var pos = 0
    regex.findAll(source).forEach { m ->
        append(source.substring(pos, m.range.first))
        val token = m.value
        when {
            token.startsWith("**") -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(token.drop(2).dropLast(2)) }
            token.startsWith("`") -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x223F51B5))) { append(token.drop(1).dropLast(1)) }
            else -> withStyle(SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) { append(token.drop(1).dropLast(1)) }
        }
        pos = m.range.last + 1
    }
    append(source.substring(pos))
}

private fun highlightCode(code: String): AnnotatedString = buildAnnotatedString {
    val keywords = setOf("fun", "val", "var", "if", "else", "return", "class", "import", "from", "def", "const", "let", "function", "true", "false", "null", "for", "in", "when", "suspend")
    val tokenPattern = Regex("""//.*|#.*|"[^"]*"|'[^']*'|\b[A-Za-z_][A-Za-z0-9_]*\b|\b\d+\b""")
    var pos = 0
    tokenPattern.findAll(code).forEach { m ->
        append(code.substring(pos, m.range.first))
        val token = m.value
        val color = when {
            token.startsWith("//") || token.startsWith("#") -> Color(0xFF7F8C75)
            token.startsWith("\"") || token.startsWith("'") -> Color(0xFFB86A4A)
            token in keywords -> Color(0xFF8B70D6)
            token.firstOrNull()?.isDigit() == true -> Color(0xFFB58640)
            else -> Color(0xFF5B9D9A)
        }
        withStyle(SpanStyle(color = color, fontFamily = FontFamily.Monospace)) { append(token) }
        pos = m.range.last + 1
    }
    append(code.substring(pos))
}

@Composable
private fun AttachmentChip(attachment: ChatAttachment, isAr: Boolean, onRemove: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
        Column(modifier = androidx.compose.ui.Modifier.padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (attachment.isImage) AsyncImage(model = attachment.uri, contentDescription = attachment.name, contentScale = ContentScale.Crop, modifier = androidx.compose.ui.Modifier.size(38.dp).clip(RoundedCornerShape(7.dp)))
                else Icon(Icons.Rounded.Description, null, modifier = androidx.compose.ui.Modifier.size(18.dp))
                Text(attachment.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp, modifier = androidx.compose.ui.Modifier.widthIn(max = 130.dp).padding(horizontal = 6.dp))
                IconButton(onClick = onRemove, modifier = androidx.compose.ui.Modifier.size(25.dp)) { Icon(Icons.Rounded.Close, "Remove", modifier = androidx.compose.ui.Modifier.size(15.dp)) }
            }
            attachmentExtractionNotice(attachment, isAr)?.let { notice ->
                Text(notice, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun AttachmentRow(attachment: ChatAttachment, isAr: Boolean) {
    val context = LocalContext.current
    val bitmap = remember(attachment.uri) {
        if (!attachment.isImage) null else runCatching { BitmapFactory.decodeStream(context.contentResolver.openInputStream(attachment.uri))?.asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) Image(bitmap, contentDescription = attachment.name, modifier = androidx.compose.ui.Modifier.size(130.dp), contentScale = ContentScale.Crop)
    else Column {
        Text("${attachment.name} · ${formatBytes(attachment.sizeBytes)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        attachmentExtractionNotice(attachment, isAr)?.let { notice ->
            Text(notice, fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
        }
    }
}

private fun attachmentExtractionNotice(attachment: ChatAttachment, isAr: Boolean): String? {
    val extracted = attachment.extractedText.orEmpty()
    if ("[تنبيه:" !in extracted) return null
    val isPdf = attachment.mimeType.equals("application/pdf", ignoreCase = true) || attachment.name.endsWith(".pdf", ignoreCase = true)
    return when {
        isPdf && ("لم يُعثر على نص قابل للاستخراج" in extracted || "تعذر استخراج نص PDF" in extracted) ->
            pick(isAr, "لم يُستخرج نص PDF؛ قد يكون ممسوحاً ضوئياً", "No selectable PDF text; it may be scanned")
        isPdf && "حجم PDF يتجاوز" in extracted ->
            pick(isAr, "تجاوز PDF حد الحجم (20MB)", "PDF exceeds the 20MB size limit")
        isPdf && "تعذر" in extracted ->
            pick(isAr, "تعذر استخراج نص PDF", "Could not extract PDF text")
        isPdf -> pick(isAr, "اقتصر استخراج PDF على حد الصفحات/الأحرف", "PDF extraction reached its page/character cap")
        "تجاوز الملف الحد الأقصى" in extracted ->
            pick(isAr, "اقتُطع النص عند 12,000 حرف", "Text capped at 12,000 characters")
        else -> pick(isAr, "تعذرت قراءة محتوى الملف النصي", "Could not read text file contents")
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "${bytes / (1024 * 1024)} MB"
}
