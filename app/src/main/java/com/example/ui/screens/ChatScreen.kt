package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.speech.RecognizerIntent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Canvas as AndroidCanvas
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Paid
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.Canvas
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.AppStrings.pick
import com.example.ui.components.ProviderBrandIcon
import com.example.ui.components.common.BayanCard
import com.example.ui.components.common.ExpandedTextEditor
import com.example.ui.ChatAttachment
import com.example.ui.ChatResponsePart
import com.example.ui.normalizeChatMediaSource
import com.example.ui.splitChatResponseMedia
import com.example.ui.isTextFileLink
import com.example.ui.chatInputText
import com.example.ui.parsedAssistant
import com.example.ui.ParsedAssistantText
import com.example.ui.ChatLinkParser
import com.example.ui.ChatMessage
import com.example.ui.ChatSession
import com.example.ui.ChatWindow
import com.example.ui.FetchedModelsState
import com.example.ui.chatModelProviderKey
import com.example.ui.chatModelsForProvider
import com.example.ui.chatModelsStateForProvider
import com.example.data.local.CustomProviderEntity
import com.example.data.model.AiModelCapabilities
import com.example.data.model.AiModelPricing
import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale
import com.example.ui.ChatAttachmentTextExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import coil.compose.AsyncImage
import java.net.HttpURLConnection
import java.net.URL

@OptIn(ExperimentalMaterial3Api::class)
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
    searchRequestId: Int = 0,
    searchGroup: String? = null,
    onSearchConsumed: () -> Unit = {},
    webSearchEnabled: Boolean,
    deepThinkingEnabled: Boolean,
    showReasoning: Boolean,
    chatModelsState: FetchedModelsState,
    chatModelPricing: Map<String, AiModelPricing>,
    chatModelCapabilities: Map<String, AiModelCapabilities>,
    customProviders: List<CustomProviderEntity>,
    onSelectChatAiProvider: (AiProviderType) -> Unit,
    onSelectSavedChatCustomProvider: (CustomProviderEntity) -> Unit,
    onSelectChatAiModel: (String) -> Unit,
    onSaveChatAiCredentials: (String, String?) -> Unit,
    onFetchChatModels: () -> Unit,
    onSend: (String, List<ChatAttachment>) -> Unit,
    onToggleWebSearch: (Boolean) -> Unit,
    onToggleDeepThinking: (Boolean) -> Unit,
    onToggleReasoningVisibility: (Boolean) -> Unit,
    onOpenAiSettings: () -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerate: () -> Unit,
    onContinueResponse: () -> Unit,
    onClear: () -> Unit,
    windows: List<ChatWindow> = emptyList(),
    onSelectWindow: (Long) -> Unit = {},
    onCloseWindow: (Long) -> Unit = {},
    onStartNewChat: (Boolean) -> Unit,
    onOpenSession: (ChatSession) -> Unit,
    onTogglePinSession: (ChatSession) -> Unit,
    onDeleteSession: (ChatSession) -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val drafts = remember { mutableStateMapOf<Long?, Pair<TextFieldValue, List<ChatAttachment>>>() }
    val draftState = remember(activeChatSessionId) {
        object {
            var editorValue: TextFieldValue
                get() = drafts[activeChatSessionId]?.first ?: TextFieldValue()
                set(value) { drafts[activeChatSessionId] = value to attachments }
            var text: String
                get() = editorValue.text
                set(value) { editorValue = TextFieldValue(value, selection = TextRange(value.length)) }
            var attachments: List<ChatAttachment>
                get() = drafts[activeChatSessionId]?.second.orEmpty()
                set(value) { drafts[activeChatSessionId] = editorValue to value }
        }
    }

    val speechInputLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val recognized = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (recognized.isNotBlank()) draftState.text = listOf(draftState.text.trimEnd(), recognized).filter(String::isNotBlank).joinToString(" ")
        }
    }
    var composerExpanded by remember(activeChatSessionId) { mutableStateOf(false) }
    var restoreComposerFocus by remember(activeChatSessionId) { mutableStateOf(false) }
    val compactComposerFocus = remember(activeChatSessionId) { FocusRequester() }
    LaunchedEffect(composerExpanded, restoreComposerFocus, isBusy) {
        if (!composerExpanded && restoreComposerFocus && !isBusy) {
            withFrameNanos { }
            compactComposerFocus.requestFocus()
            restoreComposerFocus = false
        }
    }
    var pickerSection by remember { mutableStateOf<ChatPickerSection?>(null) }
    var showChatSettings by remember { mutableStateOf(false) }
    LaunchedEffect(searchRequestId) {
        if (searchRequestId != 0) {
            if (searchGroup == "providers") {
                showChatSettings = false
                pickerSection = ChatPickerSection.Providers
            } else {
                pickerSection = null
                showChatSettings = true
            }
            onSearchConsumed()
        }
    }
    val canUseWebSearch = chatAiConfig.youSearchApiKey.isNotBlank() || chatAiConfig.aiProvider == AiProviderType.GROKCLOUD
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showDrawingDialog by remember { mutableStateOf(false) }
    var attachmentError by remember { mutableStateOf<String?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val attachmentSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var drawerSearch by remember { mutableStateOf("") }
    var showDrawerOptions by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    var shouldFollowLatest by remember(activeChatSessionId) { mutableStateOf(true) }
    var userScrollRevision by remember(activeChatSessionId) { mutableStateOf(0) }
    val expectedLastItemIndex = (if (messages.isEmpty()) 1 else 0) + messages.size +
        (if (isBusy) 1 else 0) + (if (errorMessage.isNullOrBlank()) 0 else 1) - 1
    val expectedLastItemIndexState by rememberUpdatedState(expectedLastItemIndex)
    val latestScrollKey by rememberUpdatedState(
        listOf(
            activeChatSessionId,
            messages.size,
            messages.lastOrNull()?.id,
            messages.lastOrNull()?.text,
            messages.lastOrNull()?.reasoning,
            isBusy,
            errorMessage,
            expectedLastItemIndex
        )
    )
    fun isNearLatestMessage(): Boolean {
        val layout = listState.layoutInfo
        val total = layout.totalItemsCount
        val lastVisible = layout.visibleItemsInfo.lastOrNull()
        return total == 0 || !listState.canScrollForward || (
            lastVisible != null && lastVisible.index >= (total - 2).coerceAtLeast(0) &&
                lastVisible.offset + lastVisible.size <= layout.viewportEndOffset + 96
            )
    }
    val userScrollConnection = remember(listState, activeChatSessionId) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                if (source == NestedScrollSource.UserInput) userScrollRevision++
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    LaunchedEffect(userScrollRevision) {
        if (userScrollRevision == 0) return@LaunchedEffect
        withFrameNanos { }
        shouldFollowLatest = isNearLatestMessage()
    }
    suspend fun snapToLatestMessage() {
        val lastIndex = expectedLastItemIndexState
        if (lastIndex < 0 || lastIndex >= listState.layoutInfo.totalItemsCount) return
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == lastIndex }) {
            listState.scrollToItem(lastIndex)
            withFrameNanos { }
        }
        val layout = listState.layoutInfo
        val last = layout.visibleItemsInfo.firstOrNull { it.index == lastIndex } ?: return
        val overflow = last.offset + last.size - (layout.viewportEndOffset - layout.afterContentPadding)
        if (overflow > 0) listState.scrollBy(overflow.toFloat())
    }
    LaunchedEffect(listState) {
        snapshotFlow { latestScrollKey to shouldFollowLatest }
            .collectLatest { (_, followLatest) ->
                if (!followLatest) return@collectLatest
                withFrameNanos { }
                snapToLatestMessage()
            }
    }
    val scrollToLatestMessage: () -> Unit = {
        shouldFollowLatest = true
    }
    fun enqueueAttachments(uris: List<Uri>) {
        uris.forEach { uri ->
            if (uri.scheme == "content") {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }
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
                        val isText = mime.startsWith("text/", ignoreCase = true) ||
                            isTextFileLink(name) || isTextFileLink(uri.toString())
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
            draftState.attachments = (draftState.attachments + added).distinctBy { it.uri }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        enqueueAttachments(uris)
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        enqueueAttachments(uris)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) cameraUri?.let { enqueueAttachments(listOf(it)) }
    }

    fun createCameraUri(): Uri? = runCatching {
        val directory = File(context.cacheDir, "camera").apply { mkdirs() }
        val imageFile = File(directory, "capture_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)
    }.getOrElse {
        attachmentError = it.message ?: pick(isAr, "تعذر فتح الكاميرا", "Could not open camera")
        null
    }

    fun closeAttachmentSheetThen(action: () -> Unit) {
        scope.launch {
            attachmentSheetState.hide()
            showAttachmentSheet = false
            delay(80)
            action()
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
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp), modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(pick(isAr, "دردشة جديدة", "New chat"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Surface(
                        onClick = { onStartNewChat(true); scope.launch { drawerState.close() } },
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                        leadingIcon = { Icon(painterResource(com.example.R.drawable.ic_search), contentDescription = null) },
                        trailingIcon = if (drawerSearch.isNotEmpty()) ({ IconButton(onClick = { drawerSearch = "" }) { Icon(painterResource(com.example.R.drawable.ic_clear), contentDescription = pick(isAr, "مسح البحث", "Clear search")) } }) else null
                    )
                    val visibleSessions = sessions.filter { it.title.contains(drawerSearch.trim(), ignoreCase = true) }
                    val pinnedSessions = visibleSessions.filter { it.pinned }
                    val otherSessions = visibleSessions.filterNot { it.pinned }
                    if (pinnedSessions.isNotEmpty()) {
                        Text(pick(isAr, "المثبتة", "Pinned"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(top = 2.dp))
                        pinnedSessions.forEach { session ->
                            HistorySessionItem(session, session.id == activeChatSessionId, isAr,
                                busy = windows.any { it.id == session.id && it.busy },
                                onOpen = { onOpenSession(session); scope.launch { drawerState.close() } },
                                onTogglePin = { onTogglePinSession(session) }, onDelete = { onDeleteSession(session) })
                        }
                    }
                    if (otherSessions.isNotEmpty()) {
                        Text(pick(isAr, "الأخيرة", "Recent"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(top = 2.dp))
                        otherSessions.forEach { session ->
                            HistorySessionItem(session, session.id == activeChatSessionId, isAr,
                                busy = windows.any { it.id == session.id && it.busy },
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
        Column(
            modifier = modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Icon(Icons.Rounded.Menu, contentDescription = pick(isAr, "سجل المحادثات", "Chat history"))
                }
                Surface(
                    onClick = { pickerSection = ChatPickerSection.Models },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = androidx.compose.ui.Modifier.weight(1f)
                ) {
                    Row(modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProviderBrandIcon(
                            providerId = chatAiConfig.aiProvider.id,
                            providerName = chatAiConfig.activeDisplayName,
                            providerType = chatAiConfig.aiProvider.name,
                            size = 26.dp
                        )
                        Spacer(androidx.compose.ui.Modifier.width(9.dp))
                        Column(modifier = androidx.compose.ui.Modifier.weight(1f)) {
                            Text(chatAiConfig.aiModel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(chatAiConfig.activeDisplayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Icon(Icons.Rounded.ArrowDropDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { showChatSettings = true }) {
                    Icon(Icons.Rounded.Settings, contentDescription = pick(isAr, "إعدادات الدردشة", "Chat settings"))
                }
                IconButton(onClick = { onStartNewChat(false) }) {
                    Icon(Icons.Rounded.Add, contentDescription = pick(isAr, "محادثة جديدة", "New chat"))
                }
            }
            val openWindows = windows.filter { it.open }
            if (openWindows.size > 1) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    openWindows.forEach { window ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = window.id == activeChatSessionId,
                                onClick = { onSelectWindow(window.id) },
                                label = {
                                    val label = window.title.ifBlank {
                                        if (window.temporary) pick(isAr, "دردشة مؤقتة", "Temporary chat")
                                        else pick(isAr, "محادثة جديدة", "New chat")
                                    }
                                    Text(label, Modifier.widthIn(max = 125.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                leadingIcon = if (window.busy) ({
                                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                }) else null
                            )
                            if (window.id == activeChatSessionId) {
                                IconButton(onClick = {
                                    drafts.remove(window.id)
                                    onCloseWindow(window.id)
                                }) { Icon(Icons.Rounded.Close, pick(isAr, "إغلاق التبويب", "Close tab")) }
                            }
                        }
                    }
                }
            }
            if (temporaryChat) {
                Text(pick(isAr, "محادثة مؤقتة · لن يتم حفظها", "Temporary chat · not saved"), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, modifier = androidx.compose.ui.Modifier.align(Alignment.CenterHorizontally).padding(bottom = 4.dp))
            }
            pickerSection?.let { initialSection ->
                ChatModelPickerDialog(
                    isAr = isAr, config = chatAiConfig, modelsState = chatModelsState,
                    pricing = chatModelPricing, capabilities = chatModelCapabilities,
                    customProviders = customProviders, initialSection = initialSection,
                    onProviderSelected = onSelectChatAiProvider,
                    onSavedCustomProviderSelected = onSelectSavedChatCustomProvider,
                    onModelSelected = { onSelectChatAiModel(it); pickerSection = null },
                    onSaveCredentials = onSaveChatAiCredentials, onFetchModels = onFetchChatModels,
                    onDismiss = { pickerSection = null }
                )
            }
            if (showChatSettings) {
                ChatSettingsSheet(
                    isAr = isAr,
                    config = chatAiConfig,
                    showReasoning = showReasoning,
                    onToggleReasoningVisibility = onToggleReasoningVisibility,
                    onOpenSearchSettings = { showChatSettings = false; onOpenAiSettings() },
                    onOpenProviders = {
                        showChatSettings = false
                        pickerSection = ChatPickerSection.Providers
                    },
                    canChangeProvider = !isBusy,
                    onDismiss = { showChatSettings = false }
                )
            }
            if (showAttachmentSheet) {
                AttachmentOptionsSheet(
                    isAr = isAr,
                    sheetState = attachmentSheetState,
                    onDismiss = { showAttachmentSheet = false },
                    onCamera = {
                        closeAttachmentSheetThen {
                            createCameraUri()?.let { uri ->
                                cameraUri = uri
                                runCatching { cameraLauncher.launch(uri) }
                                    .onFailure { attachmentError = it.message ?: pick(isAr, "لا يتوفر تطبيق كاميرا متوافق", "No compatible camera app is available") }
                            }
                        }
                    },
                    onImage = { closeAttachmentSheetThen { imagePicker.launch(arrayOf("image/*")) } },
                    onDrawing = { closeAttachmentSheetThen { showDrawingDialog = true } },
                    onFile = { closeAttachmentSheetThen { picker.launch(arrayOf("*/*")) } }
                )
            }
            if (showDrawingDialog) {
                QuickDrawingDialog(
                    isAr = isAr,
                    onDismiss = { showDrawingDialog = false },
                    onSave = { bitmap ->
                        showDrawingDialog = false
                        runCatching {
                            val directory = File(context.cacheDir, "drawings").apply { mkdirs() }
                            val file = File(directory, "drawing_${System.currentTimeMillis()}.png")
                            FileOutputStream(file).use { output -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, output) }
                            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        }.onSuccess { uri -> enqueueAttachments(listOf(uri)) }
                            .onFailure { attachmentError = it.message ?: pick(isAr, "تعذر حفظ الرسم", "Could not save drawing") }
                    }
                )
            }
            attachmentError?.let { error ->
                AlertDialog(
                    onDismissRequest = { attachmentError = null },
                    confirmButton = { TextButton(onClick = { attachmentError = null }) { Text(pick(isAr, "حسنًا", "OK")) } },
                    title = { Text(pick(isAr, "تعذر إرفاق العنصر", "Attachment unavailable")) },
                    text = { Text(error) }
                )
            }
            Box(
                modifier = androidx.compose.ui.Modifier.weight(1f).fillMaxWidth()
                    .nestedScroll(userScrollConnection)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = androidx.compose.ui.Modifier.fillMaxSize().testTag("chat_messages"),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Column(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(top = 34.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = androidx.compose.ui.Modifier.size(64.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = androidx.compose.ui.Modifier.size(30.dp)) }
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
                        message = message, isAr = isAr, showThinking = showReasoning, onRegenerate = onRegenerate,
                        onEdit = { draftState.text = message.chatInputText() }, isLastAssistant = !message.isUser && message.id == messages.lastOrNull()?.id,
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
                if (!shouldFollowLatest && listState.layoutInfo.totalItemsCount > 0) {
                    Surface(
                        onClick = { scrollToLatestMessage() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 4.dp,
                        modifier = androidx.compose.ui.Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp)
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = pick(isAr, "الانتقال إلى أحدث رسالة", "Scroll to latest message"), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = androidx.compose.ui.Modifier.padding(7.dp).size(25.dp))
                    }
                }
            }
            if (composerExpanded) {
                ExpandedTextEditor(
                    title = pick(isAr, "كتابة الرسالة", "Compose message"),
                    collapseLabel = pick(isAr, "تصغير مساحة الرسالة", "Collapse message editor"),
                    value = draftState.editorValue,
                    onValueChange = { draftState.editorValue = it },
                    onCollapse = { composerExpanded = false; restoreComposerFocus = true },
                    enabled = !isBusy,
                    fieldTag = "expanded_chat_editor"
                ) {
                    IconButton(onClick = { composerExpanded = false; showAttachmentSheet = true }, enabled = !isBusy) {
                        Icon(painterResource(com.example.R.drawable.ic_add_pdf_menu), pick(isAr, "إرفاق أو إضافة", "Attach or add"))
                    }
                    TextButton(onClick = {
                        onSend(draftState.text.trim(), draftState.attachments)
                        draftState.text = ""
                        draftState.attachments = emptyList()
                        composerExpanded = false
                    }, enabled = !isBusy && (draftState.text.isNotBlank() || draftState.attachments.isNotEmpty())) {
                        Icon(Icons.Rounded.Send, null)
                        Spacer(Modifier.width(6.dp))
                        Text(pick(isAr, "إرسال", "Send"))
                    }
                }
            }
            if (draftState.attachments.isNotEmpty()) {
                Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    draftState.attachments.forEach { attachment -> AttachmentChip(attachment, isAr) { draftState.attachments = draftState.attachments - attachment } }
                }
            }
            BayanCard(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp, top = 6.dp)
                    .imePadding()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f), RoundedCornerShape(28.dp))
            ) {
                Column(modifier = androidx.compose.ui.Modifier.padding(horizontal = 2.dp, vertical = 0.dp)) {
                    OutlinedTextField(
                        value = draftState.editorValue, onValueChange = { draftState.editorValue = it },
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth().heightIn(min = 44.dp, max = 140.dp)
                            .focusRequester(compactComposerFocus).testTag("compact_chat_editor")
                            .onFocusChanged { focus ->
                                if (focus.isFocused) scrollToLatestMessage()
                            },
                        placeholder = { Text(pick(isAr, "اكتب رسالتك…", "Message Bayan…")) },
                        trailingIcon = {
                            IconButton(onClick = { composerExpanded = true }, enabled = !isBusy) {
                                Icon(Icons.Rounded.Fullscreen, pick(isAr, "توسيع مساحة الرسالة", "Expand message editor"))
                            }
                        },
                        maxLines = 6, enabled = !isBusy,
                        shape = RoundedCornerShape(18.dp)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isBusy) {
                                    IconButton(onClick = onStopGeneration) {
                                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = CircleShape) {
                                            Icon(Icons.Rounded.Stop, pick(isAr, "إيقاف التوليد", "Stop generating"), tint = MaterialTheme.colorScheme.onErrorContainer, modifier = androidx.compose.ui.Modifier.padding(9.dp).size(21.dp))
                                        }
                                    }
                                } else {
                                    val hasMessage = draftState.text.isNotBlank() || draftState.attachments.isNotEmpty()
                                    IconButton(onClick = {
                                        if (hasMessage) {
                                            onSend(draftState.text.trim(), draftState.attachments)
                                            draftState.text = ""
                                            draftState.attachments = emptyList()
                                        } else {
                                            val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isAr) "ar" else "en")
                                                putExtra(RecognizerIntent.EXTRA_PROMPT, pick(isAr, "تحدث لإملاء رسالتك", "Speak your message"))
                                            }
                                            runCatching { speechInputLauncher.launch(speechIntent) }
                                                .onFailure { Toast.makeText(context, pick(isAr, "الإملاء الصوتي غير متاح على هذا الجهاز", "Voice input is unavailable"), Toast.LENGTH_SHORT).show() }
                                        }
                                    }) {
                                        Icon(
                                            if (hasMessage) Icons.Rounded.Send else Icons.Rounded.Mic,
                                            contentDescription = if (hasMessage) pick(isAr, "إرسال", "Send") else pick(isAr, "إملاء صوتي", "Voice input"),
                                            tint = if (hasMessage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = androidx.compose.ui.Modifier.size(25.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { showAttachmentSheet = true }, enabled = !isBusy) {
                                    Icon(painterResource(com.example.R.drawable.ic_add_pdf_menu), pick(isAr, "إرفاق أو إضافة", "Attach or add"))
                                }
                            }
                            Spacer(androidx.compose.ui.Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                ChatModePill(
                                    label = pick(isAr, "بحث", "Search"),
                                    icon = Icons.Rounded.Language,
                                    selected = canUseWebSearch && webSearchEnabled,
                                    contentDescription = if (canUseWebSearch) {
                                        pick(isAr, "تبديل بحث الويب عبر ${if (chatAiConfig.youSearchApiKey.isNotBlank()) "You.com" else "GrokCloud"}", "Toggle web search via ${if (chatAiConfig.youSearchApiKey.isNotBlank()) "You.com" else "GrokCloud"}")
                                    } else pick(isAr, "إعداد مفتاح You.com للبحث في الويب", "Set up a You.com key for web search"),
                                    onClick = {
                                        if (canUseWebSearch) onToggleWebSearch(!webSearchEnabled) else onOpenAiSettings()
                                    }
                                )
                                ChatModePill(
                                    label = pick(isAr, "تفكير", "Think"),
                                    icon = Icons.Rounded.Psychology,
                                    selected = deepThinkingEnabled,
                                    contentDescription = pick(isAr, "تبديل وضع التفكير", "Toggle careful response mode"),
                                    onClick = { onToggleDeepThinking(!deepThinkingEnabled) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    val containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val foregroundColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        modifier = androidx.compose.ui.Modifier.border(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.42f) else MaterialTheme.colorScheme.outlineVariant,
            shape
        )
    ) {
        Row(
            modifier = androidx.compose.ui.Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(label, color = foregroundColor, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
            Icon(icon, contentDescription = contentDescription, tint = foregroundColor, modifier = androidx.compose.ui.Modifier.size(23.dp))
        }
    }
}

private enum class ChatPickerSection { Providers, Models }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatSettingsSheet(
    isAr: Boolean,
    config: AiProviderConfig,
    showReasoning: Boolean,
    canChangeProvider: Boolean,
    onToggleReasoningVisibility: (Boolean) -> Unit,
    onOpenSearchSettings: () -> Unit,
    onOpenProviders: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = androidx.compose.ui.Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(pick(isAr, "إعدادات الدردشة", "Chat settings"), style = MaterialTheme.typography.titleLarge)
            Surface(
                onClick = onOpenProviders,
                enabled = canChangeProvider,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProviderBrandIcon(config.aiProvider.id, config.activeDisplayName, config.aiProvider.name, size = 30.dp)
                    Column(modifier = androidx.compose.ui.Modifier.weight(1f)) {
                        Text(pick(isAr, "مزوّد الدردشة والنموذج", "Chat provider and model"),
                            style = MaterialTheme.typography.titleSmall)
                        Text("${config.activeDisplayName} · ${config.aiModel}",
                            style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                }
            }
            HorizontalDivider()
            ChatSettingSwitch(
                pick(isAr, "إظهار خانة التفكير", "Show reasoning section"),
                pick(isAr, "اعرض التفكير الذي يرسله المزوّد في قسم قابل للطي.", "Show reasoning supplied by the provider in a collapsible section."),
                showReasoning, onToggleReasoningVisibility
            )
            TextButton(onClick = onOpenSearchSettings) {
                Text(pick(isAr, "إعداد مزوّد بحث الويب", "Configure web search provider"))
            }
        }
    }
}

@Composable
private fun ChatSettingSwitch(
    label: String,
    detail: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = androidx.compose.ui.Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled,
            modifier = androidx.compose.ui.Modifier.semantics { contentDescription = label })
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
    customProviders: List<CustomProviderEntity>,
    initialSection: ChatPickerSection,
    onProviderSelected: (AiProviderType) -> Unit,
    onSavedCustomProviderSelected: (CustomProviderEntity) -> Unit,
    onModelSelected: (String) -> Unit,
    onSaveCredentials: (String, String?) -> Unit,
    onFetchModels: () -> Unit,
    onDismiss: () -> Unit
) {
    val providerKey = chatModelProviderKey(config)
    var section by remember(initialSection) { mutableStateOf(initialSection) }
    LaunchedEffect(providerKey, section) {
        if (section == ChatPickerSection.Models) onFetchModels()
    }
    var query by remember(providerKey) { mutableStateOf("") }
    var apiKey by remember(providerKey) { mutableStateOf(config.aiApiKey) }
    var customBaseUrl by remember(providerKey) { mutableStateOf(config.aiCustomBaseUrl) }
    val providerModelsState = chatModelsStateForProvider(config, modelsState)
    val models = chatModelsForProvider(config, providerModelsState)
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
                Text(pick(isAr, "مزوّدو الدردشة والنماذج", "Chat providers and models"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = androidx.compose.ui.Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, pick(isAr, "إغلاق", "Close")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = section == ChatPickerSection.Providers,
                    onClick = { section = ChatPickerSection.Providers },
                    label = { Text(pick(isAr, "المزوّدون", "Providers")) }
                )
                FilterChip(
                    selected = section == ChatPickerSection.Models,
                    onClick = { section = ChatPickerSection.Models },
                    label = { Text(pick(isAr, "النماذج", "Models")) }
                )
            }
            Text(config.activeDisplayName, style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (section == ChatPickerSection.Providers) {
                LazyRow(
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(AiProviderType.entries, key = { it.id }) { provider ->
                        val selected = provider == config.aiProvider &&
                            (provider != AiProviderType.CUSTOM || customProviders.none { it.id == config.activeCustomProviderId })
                        val name = if (provider == AiProviderType.CUSTOM) "Custom" else provider.displayNameEn
                        Surface(
                            onClick = { onProviderSelected(provider) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                            modifier = androidx.compose.ui.Modifier
                                .widthIn(min = 90.dp, max = 160.dp)
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Column(
                                modifier = androidx.compose.ui.Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ProviderBrandIcon(
                                    providerId = provider.id,
                                    providerName = name.ifBlank { provider.displayNameEn },
                                    providerType = provider.name,
                                    size = 34.dp
                                )
                                Text(
                                    if (isAr) provider.displayNameAr else provider.displayNameEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    items(customProviders, key = { "saved-custom-${it.id}" }) { savedProvider ->
                        val selected = config.aiProvider == AiProviderType.CUSTOM &&
                            config.activeCustomProviderId == savedProvider.id
                        Surface(
                            onClick = { onSavedCustomProviderSelected(savedProvider) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                            modifier = androidx.compose.ui.Modifier
                                .widthIn(min = 90.dp, max = 160.dp)
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Column(
                                modifier = androidx.compose.ui.Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ProviderBrandIcon(
                                    providerId = AiProviderType.CUSTOM.id,
                                    providerName = savedProvider.name,
                                    providerType = "CUSTOM",
                                    size = 34.dp
                                )
                                Text(
                                    savedProvider.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (config.aiProvider.requiresApiKey) {
                    OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, modifier = androidx.compose.ui.Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), label = { Text(pick(isAr, "مفتاح API الخاص بالدردشة", "Chat API key")) })
                }
                if (config.aiProvider == AiProviderType.CUSTOM) {
                    OutlinedTextField(value = customBaseUrl, onValueChange = { customBaseUrl = it }, modifier = androidx.compose.ui.Modifier.fillMaxWidth(), singleLine = true, label = { Text(pick(isAr, "عنوان API المخصص", "Custom API URL")) })
                }
                if (config.aiProvider.requiresApiKey || config.aiProvider == AiProviderType.CUSTOM) {
                    Button(onClick = { onSaveCredentials(apiKey, customBaseUrl.takeIf { config.aiProvider == AiProviderType.CUSTOM }) }) {
                        Text(pick(isAr, "حفظ بيانات المزوّد", "Save provider settings"))
                    }
                }
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    placeholder = { Text(pick(isAr, "أدخل اسم النموذج للتصفية", "Enter a model name to filter")) },
                    shape = RoundedCornerShape(18.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(pick(isAr, "${models.size} نموذج", "${models.size} models"),
                        style = MaterialTheme.typography.labelMedium, modifier = androidx.compose.ui.Modifier.weight(1f))
                    TextButton(onClick = onFetchModels, enabled = providerModelsState !is FetchedModelsState.Loading) {
                        Text(if (providerModelsState is FetchedModelsState.Loading)
                            pick(isAr, "جارٍ الجلب…", "Loading…") else pick(isAr, "تحديث النماذج", "Refresh models"))
                    }
                }
                when (val state = providerModelsState) {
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
            Spacer(androidx.compose.ui.Modifier.height(12.dp))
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
            ProviderBrandIcon(
                providerId = provider.id,
                providerType = provider.name,
                modelId = model,
                modelName = model,
                providerName = "${customName.orEmpty()} ${provider.displayNameEn}",
                preferProviderBrand = false
            )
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
    busy: Boolean,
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
                if (busy || selected) Text(if (busy) pick(isAr, "جارٍ الرد…", "Generating…") else pick(isAr, "المحادثة الحالية", "Current chat"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f))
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

private data class ParsedAssistantMedia(
    val source: String,
    val parts: List<ChatResponsePart>,
    val renderedImages: Set<String>
)

@Composable
private fun AssistantResponseContent(
    markdown: String,
    isAr: Boolean,
    onCopy: (String) -> Unit,
    attachments: List<ChatAttachment>,
    isStreaming: Boolean
) {
    var parsedContent by remember { mutableStateOf<ParsedAssistantMedia?>(null) }
    LaunchedEffect(markdown, isStreaming) {
        if (isStreaming) return@LaunchedEffect
        val parsed = withContext(Dispatchers.Default) {
            val parts = splitChatResponseMedia(markdown)
            ParsedAssistantMedia(
                source = markdown,
                parts = parts,
                renderedImages = parts.mapNotNull { it.imageSource }.map(::normalizeChatMediaSource).toSet()
            )
        }
        parsedContent = parsed
    }
    val currentContent = parsedContent?.takeIf { it.source == markdown }
    val renderedImages = currentContent?.renderedImages.orEmpty()
    val firstText = currentContent?.parts?.firstNotNullOfOrNull { it.text?.takeIf(String::isNotBlank) }
    val canFold = !isStreaming && firstText != null && (firstText.length > 480 || firstText.lineSequence().take(8).count() >= 8)
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isStreaming || currentContent == null) {
            if (markdown.isNotBlank()) {
                SelectionContainer {
                    Text(markdown, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        } else if (canFold && !expanded && firstText != null) {
            SelectionContainer {
                Text(
                    firstText.take(480),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = CHAT_PREVIEW_LINES,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            currentContent.parts.forEach { part ->
                when {
                    part.imageSource != null -> GeneratedChatImageCard(
                        part.imageSource, part.imageLabel ?: pick(isAr, "صورة", "Image"), isAr
                    )
                    part.textFileSource != null -> ChatTextFileLinkCard(
                        part.textFileSource, part.textFileName ?: part.textFileSource.substringAfterLast('/'), isAr
                    )
                    !part.text.isNullOrBlank() -> MarkdownContent(part.text, isAr, onCopy)
                }
            }
        }
        if (canFold) ChatFoldButton(expanded, isAr) { expanded = !expanded }
        attachments.forEach { attachment ->
            val duplicateImage = attachment.isImage && (!canFold || expanded) &&
                normalizeChatMediaSource(attachment.uri.toString()) in renderedImages
            if (!duplicateImage) ChatMediaAttachmentRow(attachment, isAr)
        }
    }
}

private val thinkingWhitespacePattern = Regex("\\s+")

private fun compactThinkingPreview(text: String): String {
    val prefix = text.take(512).replace(thinkingWhitespacePattern, " ").trim()
    return if (prefix.length > 115) prefix.take(115).trimEnd() + "…"
    else if (text.length > 512) prefix + "…" else prefix
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isAr: Boolean,
    showThinking: Boolean,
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
        var expanded by rememberSaveable(message.id, message.text) { mutableStateOf(false) }
        var hasMore by remember(message.text) { mutableStateOf(false) }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
                modifier = Modifier.widthIn(max = 340.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 8.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    if (message.text.isNotBlank()) {
                        SelectionContainer {
                            Text(
                                message.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = if (expanded) Int.MAX_VALUE else CHAT_PREVIEW_LINES,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { if (!expanded) hasMore = it.hasVisualOverflow }
                            )
                        }
                    }
                    message.attachments.forEach { ChatMediaAttachmentRow(it, isAr) }
                    if (message.text.isNotBlank()) {
                        Row(modifier = Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                            if (hasMore || expanded) ChatFoldButton(expanded, isAr) { expanded = !expanded }
                            IconButton(onClick = { copyText(message.text.trim()) }) {
                                Icon(
                                    painter = painterResource(id = com.example.R.drawable.ic_archive_output_copy),
                                    contentDescription = pick(isAr, "نسخ رسالتي", "Copy my message"),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        Column(modifier = androidx.compose.ui.Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = androidx.compose.ui.Modifier.size(28.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = com.example.R.drawable.ic_archive_chat),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = androidx.compose.ui.Modifier.size(16.dp)
                        )
                    }
                }
                Text("Bayan · AI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Supports tagged and plain-text reasoning labels during live generation.
            val streaming = isLastAssistant && !canContinue
            val parsedText = remember(message, streaming) { message.parsedAssistant(streaming) }
            val thought = parsedText.thinking
            val body = parsedText.answer
            if (showThinking && thought.isNotBlank()) {
                val thinkingPreview = remember(thought) { compactThinkingPreview(thought) }
                Surface(
                    onClick = { thoughtExpanded = !thoughtExpanded },
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                ) {
                    Column(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (thoughtExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowRight,
                                contentDescription = pick(isAr, "توسيع التفكير", "Expand reasoning"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = androidx.compose.ui.Modifier.size(22.dp)
                            )
                            Icon(Icons.Rounded.Psychology, null, tint = MaterialTheme.colorScheme.primary, modifier = androidx.compose.ui.Modifier.size(18.dp))
                            Text(
                                if (streaming && body.isBlank()) pick(isAr, "جارٍ التفكير", "Thinking")
                                else pick(isAr, "التفكير", "Reasoning"),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!thoughtExpanded) {
                                Text(
                                    thinkingPreview,
                                    modifier = androidx.compose.ui.Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        AnimatedVisibility(visible = thoughtExpanded) {
                            Column(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                SelectionContainer {
                                    Text(thought, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 20.sp)
                                }
                                TextButton(onClick = { copyText(thought) }, modifier = androidx.compose.ui.Modifier.align(Alignment.End)) {
                                    Icon(
                                        painter = painterResource(id = com.example.R.drawable.ic_archive_output_copy),
                                        contentDescription = null,
                                        tint = Color.Unspecified,
                                        modifier = androidx.compose.ui.Modifier.size(15.dp)
                                    )
                                    Text(pick(isAr, "نسخ التفكير", "Copy reasoning"), modifier = androidx.compose.ui.Modifier.padding(start = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
            if (body.isNotBlank() || message.attachments.isNotEmpty()) {
                AssistantResponseContent(body, isAr, copyText, message.attachments, streaming)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { copyText(body.trim()) }, enabled = body.isNotBlank(), modifier = androidx.compose.ui.Modifier.size(38.dp)) {
                    Icon(
                        painter = painterResource(id = com.example.R.drawable.ic_archive_output_copy),
                        contentDescription = pick(isAr, "نسخ الرد", "Copy response"),
                        tint = Color.Unspecified,
                        modifier = androidx.compose.ui.Modifier.size(18.dp)
                    )
                }
                if (message.responseIncomplete && isLastAssistant && body.isNotBlank()) {
                    TextButton(onClick = onContinue, enabled = canContinue) {
                        Icon(
                            painter = painterResource(id = com.example.R.drawable.ic_archive_continue),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = androidx.compose.ui.Modifier.size(17.dp)
                        )
                        Text(pick(isAr, "متابعة الرد", "Continue response"), modifier = androidx.compose.ui.Modifier.padding(start = 5.dp))
                    }
                }
                if (isLastAssistant) IconButton(onClick = onRegenerate, modifier = androidx.compose.ui.Modifier.size(38.dp)) { Icon(Icons.Rounded.Refresh, pick(isAr, "إعادة التوليد", "Regenerate"), modifier = androidx.compose.ui.Modifier.size(19.dp)) }
                IconButton(onClick = onEdit, enabled = body.isNotBlank(), modifier = androidx.compose.ui.Modifier.size(38.dp)) { Icon(Icons.Rounded.Edit, pick(isAr, "تعديل النص", "Edit text"), modifier = androidx.compose.ui.Modifier.size(18.dp)) }
                IconButton(onClick = {
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, body.trim()) }
                    context.startActivity(android.content.Intent.createChooser(intent, pick(isAr, "مشاركة الرد", "Share response")))
                }, enabled = body.isNotBlank(), modifier = androidx.compose.ui.Modifier.size(38.dp)) { Icon(Icons.Rounded.Share, pick(isAr, "مشاركة", "Share"), modifier = androidx.compose.ui.Modifier.size(18.dp)) }
            }
        }
    }
}

private const val CHAT_PREVIEW_LINES = 5

@Composable
private fun ChatFoldButton(expanded: Boolean, isAr: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(
            if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            if (expanded) pick(isAr, "طي النص", "Collapse text") else pick(isAr, "عرض النص كاملاً", "Expand text")
        )
    }
}

private const val LARGE_CHAT_RESPONSE_RENDER_LIMIT = 24_000

private data class MarkdownCodeBlock(
    val start: Int,
    val end: Int,
    val language: String,
    val code: String,
    val highlighted: AnnotatedString
)

@Composable
private fun MarkdownContent(markdown: String, isAr: Boolean, onCopy: (String) -> Unit) {
    if (markdown.length > LARGE_CHAT_RESPONSE_RENDER_LIMIT) {
        SelectionContainer { Text(markdown, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface) }
        return
    }
    var parsedMarkdown by remember { mutableStateOf<String?>(null) }
    var parts by remember { mutableStateOf<List<MarkdownCodeBlock>>(emptyList()) }
    LaunchedEffect(markdown) {
        val blocks = withContext(Dispatchers.Default) {
            Regex("""```([\w+-]*)\s*\n([\s\S]*?)```""").findAll(markdown).map { match ->
                val language = match.groupValues[1].ifBlank { "code" }
                val code = match.groupValues[2].trimEnd()
                MarkdownCodeBlock(match.range.first, match.range.last, language, code, highlightCode(code))
            }.toList()
        }
        parts = blocks
        parsedMarkdown = markdown
    }
    if (parsedMarkdown != markdown) {
        SelectionContainer { Text(markdown, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface) }
        return
    }
    if (parts.isEmpty()) {
        SelectionContainer { MarkdownLines(markdown, isAr) }
        return
    }
    var expandedCode by remember { mutableStateOf<Pair<String, String>?>(null) }
    var cursor = 0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parts.forEach { block ->
            if (block.start > cursor) SelectionContainer { MarkdownLines(markdown.substring(cursor, block.start).trim(), isAr) }
            val language = block.language
            val code = block.code
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = androidx.compose.ui.Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onCopy(code) }, modifier = androidx.compose.ui.Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.ContentCopy, pick(isAr, "نسخ الكود", "Copy code"), modifier = androidx.compose.ui.Modifier.size(17.dp))
                            }
                            IconButton(onClick = { expandedCode = language to code }, modifier = androidx.compose.ui.Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Fullscreen, pick(isAr, "تكبير الكود", "Expand code"), modifier = androidx.compose.ui.Modifier.size(18.dp))
                            }
                        }
                        Text(language, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        SelectionContainer {
                            Text(
                                block.highlighted,
                                modifier = androidx.compose.ui.Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(14.dp),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Start,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
            cursor = block.end + 1
        }
        if (cursor < markdown.length) SelectionContainer { MarkdownLines(markdown.substring(cursor).trim(), isAr) }
    }
    expandedCode?.let { (language, code) ->
        Dialog(
            onDismissRequest = { expandedCode = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(12.dp)
            ) {
                Column {
                    Row(
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(language, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = androidx.compose.ui.Modifier.weight(1f))
                        IconButton(onClick = { onCopy(code) }) { Icon(Icons.Rounded.ContentCopy, pick(isAr, "نسخ الكود", "Copy code")) }
                        IconButton(onClick = { expandedCode = null }) { Icon(Icons.Rounded.Close, pick(isAr, "إغلاق", "Close")) }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        SelectionContainer {
                            Text(
                                code,
                                modifier = androidx.compose.ui.Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(14.dp),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Start,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
        }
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
                                        MarkdownInlineText(
                                            cell,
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
                line.startsWith("### ") -> { MarkdownInlineText(line.removePrefix("### "), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); index++ }
                line.startsWith("## ") -> { MarkdownInlineText(line.removePrefix("## "), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); index++ }
                line.startsWith("# ") -> { MarkdownInlineText(line.removePrefix("# "), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); index++ }
                line.startsWith("- ") || line.startsWith("* ") || Regex("^\\d+\\. ").containsMatchIn(line) -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(if (line.startsWith("-") || line.startsWith("*")) "•" else line.substringBefore(" "), color = MaterialTheme.colorScheme.primary); MarkdownInlineText(line.substringAfter(" "), modifier = androidx.compose.ui.Modifier.weight(1f)) }
                    index++
                }
                line.startsWith("> ") -> { MarkdownInlineText(line.removePrefix("> "), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = androidx.compose.ui.Modifier.padding(start = 10.dp).border(width = 2.dp, color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(2.dp)).padding(start = 8.dp)); index++ }
                else -> { MarkdownInlineText(line, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, lineHeight = 25.sp); index++ }
            }
        }
    }
}

private fun inlineMarkdown(source: String): AnnotatedString = ChatLinkParser.inlineMarkdown(source)

@Composable
private fun MarkdownInlineText(
    text: String,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight? = null,
    lineHeight: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val annotated = remember(text) { ChatLinkParser.inlineMarkdown(text) }
    ClickableText(
        text = annotated,
        modifier = modifier,
        style = style.copy(color = color, fontWeight = fontWeight, lineHeight = lineHeight),
        onClick = { offset ->
            annotated.getStringAnnotations(ChatLinkParser.annotationTag(), offset, offset)
                .firstOrNull()?.let { annotation ->
                    runCatching { uriHandler.openUri(annotation.item) }
                }
        }
    )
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttachmentOptionsSheet(
    isAr: Boolean,
    sheetState: androidx.compose.material3.SheetState,
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onImage: () -> Unit,
    onDrawing: () -> Unit,
    onFile: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(pick(isAr, "إضافة إلى المحادثة", "Add to chat"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AttachmentActionCard(Icons.Rounded.CameraAlt, pick(isAr, "التقاط صورة", "Take photo"), onCamera, androidx.compose.ui.Modifier.weight(1f))
                    AttachmentActionCard(Icons.Rounded.Image, pick(isAr, "صورة", "Image"), onImage, androidx.compose.ui.Modifier.weight(1f))
                    AttachmentActionCard(Icons.Rounded.Brush, pick(isAr, "رسم", "Draw"), onDrawing, androidx.compose.ui.Modifier.weight(1f))
                    AttachmentActionCard(Icons.Rounded.AttachFile, pick(isAr, "رفع ملف", "Upload file"), onFile, androidx.compose.ui.Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AttachmentActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.height(98.dp)
    ) {
        Column(
            modifier = androidx.compose.ui.Modifier.fillMaxSize().padding(horizontal = 3.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = androidx.compose.ui.Modifier.size(24.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun QuickDrawingDialog(
    isAr: Boolean,
    onDismiss: () -> Unit,
    onSave: (Bitmap) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var canvasSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val inkColor = MaterialTheme.colorScheme.onSurface
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp) {
            Column(modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(pick(isAr, "رسم سريع", "Quick drawing"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(pick(isAr, "ارسم داخل المساحة ثم أرفق الرسم كصورة.", "Draw in the area; your sketch will be attached as an image."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Canvas(
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth().height(300.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                        .then(androidx.compose.ui.Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { strokes.add(listOf(it)) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    if (strokes.isNotEmpty()) strokes[strokes.lastIndex] = strokes.last() + change.position
                                }
                            )
                        })
                        .onSizeChanged { canvasSize = it }
                ) {
                    strokes.forEach { points ->
                        if (points.size == 1) drawCircle(inkColor, radius = 3.dp.toPx(), center = points.first())
                        else points.zipWithNext().forEach { (start, end) ->
                            drawLine(inkColor, start, end, strokeWidth = 5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                    }
                }
                Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { strokes.clear() }, modifier = androidx.compose.ui.Modifier.weight(1f)) { Text(pick(isAr, "مسح", "Clear")) }
                    TextButton(onClick = onDismiss, modifier = androidx.compose.ui.Modifier.weight(1f)) { Text(pick(isAr, "إلغاء", "Cancel")) }
                    Button(
                        onClick = {
                            val width = 1024
                            val height = 768
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            val canvas = AndroidCanvas(bitmap)
                            canvas.drawColor(android.graphics.Color.WHITE)
                            if (canvasSize.width > 0 && canvasSize.height > 0) {
                                val scaleX = width.toFloat() / canvasSize.width
                                val scaleY = height.toFloat() / canvasSize.height
                                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = android.graphics.Color.BLACK
                                    style = Paint.Style.STROKE
                                    strokeWidth = 5f * scaleX
                                    strokeCap = Paint.Cap.ROUND
                                    strokeJoin = Paint.Join.ROUND
                                }
                                strokes.forEach { points ->
                                    if (points.isNotEmpty()) {
                                        val path = AndroidPath().apply {
                                            moveTo(points.first().x * scaleX, points.first().y * scaleY)
                                            points.drop(1).forEach { lineTo(it.x * scaleX, it.y * scaleY) }
                                        }
                                        canvas.drawPath(path, paint)
                                        if (points.size == 1) canvas.drawCircle(points.first().x * scaleX, points.first().y * scaleY, paint.strokeWidth / 2f, paint)
                                    }
                                }
                            }
                            onSave(bitmap)
                        },
                        modifier = androidx.compose.ui.Modifier.weight(1f),
                        enabled = strokes.isNotEmpty()
                    ) { Text(pick(isAr, "إرفاق الرسم", "Attach drawing"), maxLines = 1) }
                }
            }
        }
    }
}
