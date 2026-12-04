package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.ui.ChatMessage
import com.example.ui.ChatSession
import com.example.ui.FetchedModelsState
import com.example.data.model.AiModelCapabilities
import com.example.data.model.AiModelPricing
import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderType
import java.util.Locale
import kotlinx.coroutines.launch
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest

@Composable
fun ChatScreen(
    isAr: Boolean,
    messages: List<ChatMessage>,
    sessions: List<ChatSession>,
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

            Surface(
                onClick = { showModelDialog = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().padding(bottom = 7.dp)
            ) {
                Row(
                    modifier = androidx.compose.ui.Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = androidx.compose.ui.Modifier.size(18.dp))
                    Text(chatAiConfig.activeDisplayName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text("·", color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(chatAiConfig.aiModel, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = androidx.compose.ui.Modifier.weight(1f))
                    ModelPriceBadge(chatModelPricing[chatAiConfig.aiModel] ?: AiModelPricing(), isAr)
                }
            }

            if (showModelDialog) {
                ChatModelPickerDialog(
                    isAr = isAr,
                    config = chatAiConfig,
                    modelsState = chatModelsState,
                    pricing = chatModelPricing,
                    capabilities = chatModelCapabilities,
                    onProviderSelected = onSelectChatAiProvider,
                    onModelSelected = { onSelectChatAiModel(it); showModelDialog = false },
                    onSaveCredentials = onSaveChatAiCredentials,
                    onFetchModels = onFetchChatModels,
                    onDismiss = { showModelDialog = false }
                )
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
    var favoriteModels by remember(config.aiProvider) { mutableStateOf(setOf<String>()) }
    val context = LocalContext.current
    val logoImageLoader = remember(context) {
        ImageLoader.Builder(context).components { add(SvgDecoder.Factory()) }.build()
    }
    val fetchedModels = (modelsState as? FetchedModelsState.Success)?.models.orEmpty()
    val models = (config.aiProvider.suggestedModels + fetchedModels + config.aiModel)
        .filter { it.contains(query.trim(), ignoreCase = true) }.distinct()
        .sortedByDescending { it in favoriteModels }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(pick(isAr, "اختيار مزوّد ونموذج الدردشة", "Choose chat provider and model")) },
        text = {
            Column(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(pick(isAr, "المزوّد", "Provider"), style = MaterialTheme.typography.labelLarge)
                androidx.compose.foundation.layout.Box {
                    TextButton(onClick = { providerMenu = true }) {
                        Text(if (isAr) config.aiProvider.displayNameAr else config.aiProvider.displayNameEn)
                    }
                    DropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                        AiProviderType.entries.forEach { provider ->
                            DropdownMenuItem(
                                text = { Text(if (isAr) provider.displayNameAr else provider.displayNameEn) },
                                onClick = { providerMenu = false; onProviderSelected(provider) }
                            )
                        }
                    }
                }
                if (config.aiProvider.requiresApiKey) {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text(pick(isAr, "مفتاح API الخاص بالدردشة", "Chat API key")) }
                    )
                }
                if (config.aiProvider == AiProviderType.CUSTOM) {
                    OutlinedTextField(
                        value = customBaseUrl,
                        onValueChange = { customBaseUrl = it },
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(pick(isAr, "عنوان API المخصص", "Custom API URL")) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onSaveCredentials(apiKey, customBaseUrl.takeIf { config.aiProvider == AiProviderType.CUSTOM }) }) {
                        Text(pick(isAr, "حفظ إعدادات الدردشة", "Save chat settings"))
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(pick(isAr, "ابحث عن نموذج…", "Search models…")) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = onFetchModels, enabled = modelsState !is FetchedModelsState.Loading) {
                        Text(if (modelsState is FetchedModelsState.Loading) pick(isAr, "جارٍ الجلب…", "Loading…") else pick(isAr, "جلب النماذج", "Fetch models"))
                    }
                }
                when (val state = modelsState) {
                    is FetchedModelsState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is FetchedModelsState.Info -> Text(state.message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    else -> Unit
                }
                models.forEach { model ->
                    Surface(
                        onClick = { onModelSelected(model) },
                        color = if (model == config.aiModel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = androidx.compose.ui.Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                val isFavorite = model in favoriteModels
                                IconButton(
                                    onClick = {
                                        favoriteModels = if (isFavorite) favoriteModels - model else favoriteModels + model
                                    },
                                    modifier = androidx.compose.ui.Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = pick(isAr, "إزالة من المفضلة", "Toggle favorite"),
                                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = androidx.compose.ui.Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(model, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    ModelCapabilityBadges(capabilities[model] ?: AiModelCapabilities(), isAr)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        ModelPriceBadge(pricing[model] ?: AiModelPricing(), isAr, showPrice = false)
                                        val price = pricing[model] ?: AiModelPricing()
                                        if (price.status == AiModelPricing.Status.PAID && price.displayPrice().isNotBlank()) {
                                            Text(price.displayPrice(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                ProviderLogo(config.aiProvider, config.activeCustomProviderName, logoImageLoader, 68.dp)
                            }
                        }
                    }
                }
                Text(
                    pick(isAr, "الأسعار مرجعية من Models.dev لكل مليون رمز؛ قد تختلف عن تسعير المزوّد أو خطتك. غير معروف لا يعني مجانيًا.", "Indicative Models.dev prices per 1M tokens; actual provider billing may differ. Unknown does not mean free."),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(pick(isAr, "إغلاق", "Close")) } }
    )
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
    if (!capabilities.metadataAvailable) {
        CapabilityTag(Icons.Rounded.HelpOutline, pick(isAr, "القدرات غير معروفة", "Unknown capabilities"), 0xFF64748B)
        return
    }
    val hasKnownCapability = capabilities.supportsText || capabilities.reasoning != null || capabilities.supportsImages ||
        capabilities.supportsAudio || capabilities.supportsVideo || capabilities.supportsFiles || capabilities.toolCalling != null
    if (!hasKnownCapability) {
        CapabilityTag(Icons.Rounded.HelpOutline, pick(isAr, "القدرات غير مكتملة", "Capabilities incomplete"), 0xFF64748B)
        return
    }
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
    val (label, tint, icon) = when (status) {
        AiModelPricing.Status.FREE -> Triple(pick(isAr, "مجاني*", "Free*"), androidx.compose.ui.graphics.Color(0xFF168B62), Icons.Rounded.CheckCircle)
        AiModelPricing.Status.PAID -> Triple(pick(isAr, "مدفوع", "Paid"), androidx.compose.ui.graphics.Color(0xFFD58A12), Icons.Rounded.Paid)
        AiModelPricing.Status.UNKNOWN -> Triple(pick(isAr, "غير معروف", "Unknown"), MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.HelpOutline)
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
