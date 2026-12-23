package com.example.ui.screens

import com.example.ui.components.common.BayanCard
import com.example.ui.components.common.BayanPrimaryButton
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.password
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.PasswordEntryItem
import com.example.data.model.PasswordServiceBrand
import com.example.ui.AppStrings.pick
import com.example.ui.components.ProvideSafeTextToolbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.security.SecureRandom
import com.example.ui.components.ServiceBrandIcon

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PasswordManagerScreen(
    isAr: Boolean,
    lockSettings: @Composable () -> Unit = {},
    entries: List<PasswordEntryItem>,
    onSaveEntry: (
        id: Long,
        siteName: String,
        siteUrl: String,
        username: String,
        password: String,
        brand: PasswordServiceBrand
    ) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onSaveEntryWithIcon: ((Long, String, String, String, String, PasswordServiceBrand, String?) -> Unit)? = null,
    onSaveEntryWithNotes: ((Long, String, String, String, String, PasswordServiceBrand, String?, String) -> Unit)? = null,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    var searchQuery by remember { mutableStateOf("") }
    var editingEntry by remember { mutableStateOf<PasswordEntryItem?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var inspectingEntryId by remember { mutableStateOf<Long?>(null) }
    var copiedNotice by remember { mutableStateOf<String?>(null) }
    var showLockSettings by remember { mutableStateOf(false) }

    if (showLockSettings) {
        PasswordLockSettingsDialog(isAr = isAr, onDismiss = { showLockSettings = false }, content = lockSettings)
    }

    val copyToSystemClipboard: (String, String) -> Unit = { label, secret ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText(label, secret)
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            clip.description.extras = android.os.PersistableBundle().apply {
                putBoolean(com.example.ime.SENSITIVE_CLIP_KEY, true)
            }
        }
        clipboard?.setPrimaryClip(clip)
        copiedNotice = if (isAr) "تم نسخ $label" else "$label copied"
    }

    if (showEditorDialog) {
        PasswordEntryEditorDialog(
            isAr = isAr,
            initial = editingEntry,
            onDismiss = {
                showEditorDialog = false
                editingEntry = null
            },
            onSave = { siteName, siteUrl, username, password, brand, localIconPath, notes ->
                onSaveEntryWithNotes?.invoke(
                    editingEntry?.id ?: 0L, siteName, siteUrl, username, password, brand, localIconPath, notes
                ) ?: onSaveEntryWithIcon?.invoke(
                    editingEntry?.id ?: 0L, siteName, siteUrl, username, password, brand, localIconPath
                ) ?: onSaveEntry(
                    editingEntry?.id ?: 0L,
                    siteName,
                    siteUrl,
                    username,
                    password,
                    brand
                )
                showEditorDialog = false
                editingEntry = null
            }
        )
    }

    val inspectingEntry = inspectingEntryId?.let { id -> entries.firstOrNull { it.id == id } }
    inspectingEntry?.let { active ->
        CredentialPopupDialog(
            isAr = isAr,
            entry = active,
            onCopyUsername = { copyToSystemClipboard(pick(isAr, "اسم المستخدم", "Username"), active.username) },
            onCopyPassword = { copyToSystemClipboard(pick(isAr, "كلمة المرور", "Password"), active.password) },
            onEdit = {
                inspectingEntryId = null
                editingEntry = active
                showEditorDialog = true
            },
            onDelete = {
                inspectingEntryId = null
                onDeleteEntry(active.id)
            },
            onDismiss = { inspectingEntryId = null }
        )
    }

    val filtered = remember(entries, searchQuery) {
        if (searchQuery.isBlank()) entries
        else entries.filter {
            it.siteName.contains(searchQuery, ignoreCase = true) ||
                it.username.contains(searchQuery, ignoreCase = true) ||
                it.siteUrl.contains(searchQuery, ignoreCase = true) ||
                it.notes.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.widthIn(max = 716.dp).fillMaxSize().testTag("password_grid"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "password_header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("password_back_button")) {
                                Icon(Icons.Rounded.ArrowBack, contentDescription = pick(isAr, "رجوع", "Back"))
                            }
                            Spacer(Modifier.weight(1f))
                            Text(pick(isAr, "مدير كلمات المرور", "Password Manager"), fontSize = 18.sp,
                                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(4f, fill = false))
                            IconButton(
                                onClick = {
                                    textToolbar.hide()
                                    focusManager.clearFocus(force = true)
                                    showLockSettings = true
                                },
                                modifier = Modifier.testTag("vault_settings_button")
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = pick(isAr, "إعدادات قفل الخزنة", "Vault lock settings"),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(21.dp))
                                    Icon(Icons.Rounded.Settings, contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp).size(14.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape).padding(1.dp))
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text(pick(isAr, "بحث", "Search"), fontSize = 14.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("password_search")
                    )
                    BayanPrimaryButton(
                        text = pick(isAr, "حساب جديد", "New Account"),
                        onClick = {
                            textToolbar.hide()
                            focusManager.clearFocus(force = true)
                            editingEntry = null
                            showEditorDialog = true
                        },
                        icon = Icons.Rounded.Add,
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("add_password_button")
                    )
                    copiedNotice?.let { notice ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                            Text(notice, color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "password_empty") {
                    BayanCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(painter = painterResource(com.example.R.drawable.ic_password_manager), contentDescription = null,
                                tint = Color.Unspecified, modifier = Modifier.size(40.dp))
                            Text(
                                text = if (searchQuery.isBlank()) pick(isAr, "خزنة كلمات المرور فارغة", "Your Password Vault is Empty")
                                    else pick(isAr, "لا توجد نتائج", "No results"),
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold
                            )
                            if (searchQuery.isBlank()) {
                                Text(pick(isAr,
                                    "احفظ مواقعك وحساباتك هنا لإدراج اسم المستخدم وكلمة المرور بضغطة واحدة من لوحة المفاتيح.",
                                    "Save your accounts here to insert usernames and passwords in one tap from the keyboard."),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(onClick = { editingEntry = null; showEditorDialog = true }, shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(pick(isAr, "إضافة أول حساب", "Add First Account"))
                                }
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { "pw_${it.id}" }) { entry ->
                    Surface(
                        onClick = {
                            textToolbar.hide()
                            focusManager.clearFocus(force = true)
                            inspectingEntryId = entry.id
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 124.dp).testTag("password_card_${entry.id}")
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    ServiceBrandIcon(brand = entry.brand, localIconPath = entry.localIconPath, size = 36.dp)
                                    Spacer(Modifier.weight(1f))
                                    Icon(Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = pick(isAr, "عرض الحساب", "Inspect credentials"),
                                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                                Text(entry.siteName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (entry.siteUrl.isNotBlank()) {
                                    Text(entry.siteUrl, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (entry.username.isNotBlank() && entry.username != entry.siteName) {
                                    Text(entry.username, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordLockSettingsDialog(isAr: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val maxHeight = (LocalConfiguration.current.screenHeightDp * .82f).dp
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(.92f).heightIn(max = maxHeight).testTag("vault_settings_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp))
                    Text(pick(isAr, "إعدادات قفل الخزنة", "Vault lock settings"),
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("vault_settings_close")) {
                        Icon(Icons.Rounded.Close, contentDescription = pick(isAr, "إغلاق", "Close"))
                    }
                }
                Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun CredentialPopupDialog(
    isAr: Boolean,
    entry: PasswordEntryItem,
    onCopyUsername: () -> Unit,
    onCopyPassword: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var reveal by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { ServiceBrandIcon(brand = entry.brand, localIconPath = entry.localIconPath, size = 44.dp) },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(entry.siteName, fontWeight = FontWeight.Bold)
                if (entry.siteUrl.isNotBlank()) {
                    Text(
                        text = entry.siteUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = onCopyUsername,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = entry.username,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onCopyUsername, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = pick(isAr, "نسخ اسم المستخدم", "Copy username"), modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Surface(
                    onClick = onCopyPassword,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().semantics { password() }.testTag("vault_secret_container")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (reveal) entry.password else "•".repeat(entry.password.length.coerceIn(8, 14)),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).semantics { password() }.testTag("vault_secret_value")
                        )
                        IconButton(onClick = { reveal = !reveal }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = if (reveal) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle visibility",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onCopyPassword, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = pick(isAr, "نسخ كلمة المرور", "Copy password"), modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (entry.notes.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text(entry.notes, style = MaterialTheme.typography.bodySmall, textAlign = if (isAr) TextAlign.End else TextAlign.Start, modifier = Modifier.fillMaxWidth().padding(12.dp))
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(pick(isAr, "حذف", "Delete"), color = MaterialTheme.colorScheme.error)
                }
                OutlinedButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(pick(isAr, "تعديل", "Edit"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(pick(isAr, "إغلاق", "Close"))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PasswordEntryEditorDialog(
    isAr: Boolean,
    initial: PasswordEntryItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, PasswordServiceBrand, String?, String) -> Unit
) {
    var siteName by remember(initial) { mutableStateOf(initial?.siteName.orEmpty()) }
    var siteUrl by remember(initial) { mutableStateOf(initial?.siteUrl.orEmpty()) }
    var suggestedName by remember(initial) { mutableStateOf<String?>(null) }
    var suggestedUrl by remember(initial) { mutableStateOf<String?>(null) }
    var username by remember(initial) { mutableStateOf(initial?.username.orEmpty()) }
    var password by remember(initial) { mutableStateOf(initial?.password.orEmpty()) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var selectedBrand by remember(initial) { mutableStateOf(initial?.brand ?: PasswordServiceBrand.GOOGLE) }
    var localIconPath by remember(initial) { mutableStateOf(initial?.localIconPath) }
    var iconBusy by remember { mutableStateOf(false) }
    var showGallery by remember { mutableStateOf(false) }
    var showFolderName by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf("") }
    var pendingUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var folders by remember { mutableStateOf<List<File>>(emptyList()) }
    var openedFolder by remember { mutableStateOf<File?>(null) }
    var galleryImages by remember { mutableStateOf<List<File>>(emptyList()) }
    var iconError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val library = remember(context) { File(context.filesDir, "password_icon_library") }

    fun refreshGallery(folder: File? = openedFolder) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                library.mkdirs()
                val dirs = library.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name.lowercase() }.orEmpty()
                val images = folder?.listFiles()?.filter { it.isFile }?.sortedBy { it.name.lowercase() }.orEmpty()
                dirs to images
            }
            folders = result.first
            galleryImages = result.second
        }
    }
    fun safeFolderName(raw: String): String = raw.trim()
        .replace('/', '_')
        .replace('\\', '_')
        .trim('.', ' ')
        .take(60)

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            iconBusy = true
            iconError = null
            scope.launch {
                val path = withContext(Dispatchers.IO) {
                    runCatching {
                        val directory = File(library, "My icons").apply { mkdirs() }
                        val destination = File(directory, "${UUID.randomUUID()}.img")
                        context.contentResolver.openInputStream(uri)?.use { input -> destination.outputStream().use(input::copyTo) }
                            ?: error("Unable to read image")
                        destination.absolutePath
                    }.getOrNull()
                }
                if (path != null) localIconPath = path
                else iconError = if (isAr) "تعذر استيراد الصورة" else "Could not import image"
                iconBusy = false
                refreshGallery()
            }
        }
    }
    val batchPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            pendingUris = uris
            folderName = ""
            showGallery = false
            showFolderName = true
        }
    }
    var showPassword by remember { mutableStateOf(false) }
    var dialogToolbarRef by remember { mutableStateOf<androidx.compose.ui.platform.TextToolbar?>(null) }

    if (showFolderName) AlertDialog(
        onDismissRequest = { showFolderName = false; pendingUris = emptyList() },
        title = { Text(pick(isAr, "اسم المجلد", "Folder name")) },
        text = { OutlinedTextField(value = folderName, onValueChange = { folderName = it }, singleLine = true, label = { Text(pick(isAr, "اسم المجلد", "Folder name")) }) },
        confirmButton = { TextButton(onClick = {
            val name = safeFolderName(folderName)
            if (name.isNotBlank()) {
                val batch = pendingUris
                showFolderName = false
                pendingUris = emptyList()
                iconBusy = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val directory = File(library, name).apply { mkdirs() }
                            batch.mapIndexedNotNull { index, uri ->
                                runCatching {
                                    val dest = File(directory, "${System.currentTimeMillis()}_${index}_${UUID.randomUUID()}.img")
                                    context.contentResolver.openInputStream(uri)?.use { input -> dest.outputStream().use(input::copyTo) } ?: error("Unreadable")
                                    dest
                                }.getOrNull()
                            }
                        }.getOrElse { emptyList() }
                    }
                    iconBusy = false
                    if (result.isNotEmpty()) {
                        openedFolder = File(library, name)
                        refreshGallery(openedFolder)
                        showGallery = true
                    } else iconError = if (isAr) "تعذر استيراد الصور" else "Could not import images"
                }
            }
        }) { Text(pick(isAr, "استيراد", "Import")) } },
        dismissButton = { TextButton(onClick = { showFolderName = false; pendingUris = emptyList() }) { Text(pick(isAr, "إلغاء", "Cancel")) } }
    )

    if (showGallery) AlertDialog(
        onDismissRequest = { showGallery = false },
        title = { Text(openedFolder?.name ?: pick(isAr, "مكتبة الأيقونات", "Icon library")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (openedFolder == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { batchPicker.launch(arrayOf("image/*")) }) { Text(pick(isAr, "استيراد عدة صور", "Import multiple")) }
                    }
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(folders.size) { i ->
                            val folder = folders[i]
                            Surface(onClick = { openedFolder = folder; refreshGallery(folder) }, shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(folder.name, modifier = Modifier.fillMaxWidth().padding(12.dp))
                            }
                        }
                        if (folders.isEmpty()) item { Text(pick(isAr, "لا توجد مجلدات بعد", "No folders yet")) }
                    }
                } else {
                    TextButton(onClick = { openedFolder = null; refreshGallery(null) }) { Text(pick(isAr, "← المجلدات", "← Folders")) }
                    LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.height(270.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(galleryImages) { file ->
                            Surface(onClick = { localIconPath = file.absolutePath; showGallery = false }, shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                ServiceBrandIcon(
                                    brand = PasswordServiceBrand.CUSTOM,
                                    localIconPath = file.absolutePath,
                                    size = 76.dp,
                                    modifier = Modifier.padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showGallery = false }) { Text(pick(isAr, "إغلاق", "Close")) } }
    )

    if (!showGallery && !showFolderName) Dialog(
        onDismissRequest = { dialogToolbarRef?.hide(); onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(0.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            TextButton(
                                onClick = {
                                    dialogToolbarRef?.hide()
                                    onSave(siteName, siteUrl, username, password, selectedBrand, localIconPath, notes)
                                },
                                enabled = username.isNotBlank() && password.isNotBlank() && !iconBusy,
                                modifier = Modifier.testTag("pw_save_button")
                            ) { Text(pick(isAr, "حفظ", "Save"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                        }
                        Text(
                            if (initial == null) pick(isAr, "حساب جديد", "New Account") else pick(isAr, "تعديل الحساب", "Edit Account"),
                            modifier = Modifier.weight(2f),
                            textAlign = TextAlign.Center,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            IconButton(onClick = { dialogToolbarRef?.hide(); onDismiss() }) {
                                CompositionLocalProvider(LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = pick(isAr, "رجوع", "Back"))
                                }
                            }
                        }
                    }
                }
                ProvideSafeTextToolbar {
                    val dialogToolbar = LocalTextToolbar.current
                    dialogToolbarRef = dialogToolbar
                    CompositionLocalProvider(LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        Column(
                            modifier = Modifier.fillMaxSize().testTag("pw_editor_viewport")
                                .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Text(pick(isAr, "الاسم *", "Name *"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    ServiceBrandIcon(brand = selectedBrand, localIconPath = localIconPath, size = 42.dp)
                                    CompositionLocalProvider(LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                                        OutlinedTextField(
                                            value = siteName,
                                            onValueChange = {
                                                siteName = it
                                                suggestedName = null
                                                if (initial == null) {
                                                    val detected = PasswordServiceBrand.detectFrom(it, "")
                                                    if (detected != PasswordServiceBrand.CUSTOM) selectedBrand = detected
                                                }
                                            },
                                            placeholder = { Text(pick(isAr, "اسم الموقع أو الخدمة", "Site or service name"), fontSize = 14.sp) },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).revealPasswordEditorField().testTag("pw_site_input")
                                        )
                                    }
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(onClick = { dialogToolbar.hide(); imagePicker.launch(arrayOf("image/*")) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)) { Text(pick(isAr, "اختيار صورة", "Choose icon"), fontSize = 12.sp) }
                                OutlinedButton(onClick = { dialogToolbar.hide(); openedFolder = null; showGallery = true; refreshGallery(null) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)) { Text(pick(isAr, "المكتبة", "Library"), fontSize = 12.sp) }
                                TextButton(onClick = { batchPicker.launch(arrayOf("image/*")) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) { Text(pick(isAr, "استيراد عدة صور", "Import images"), fontSize = 12.sp) }
                                if (localIconPath != null) TextButton(onClick = { localIconPath = null }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) { Text(pick(isAr, "إزالة", "Remove"), fontSize = 12.sp) }
                                if (iconBusy) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            }
                            iconError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PasswordServiceBrand.entries.forEach { brand ->
                                    FilterChip(
                                        selected = selectedBrand == brand,
                                        onClick = {
                                            dialogToolbar.hide()
                                            selectedBrand = brand
                                            localIconPath = null
                                            if (siteName.isBlank() || (suggestedName != null && siteName == suggestedName)) {
                                                siteName = if (brand == PasswordServiceBrand.CUSTOM) "" else brand.labelEn
                                                suggestedName = siteName.takeIf { it.isNotEmpty() }
                                            }
                                            if (siteUrl.isBlank() || (suggestedUrl != null && siteUrl == suggestedUrl)) {
                                                siteUrl = brand.defaultUrl
                                                suggestedUrl = siteUrl.takeIf { it.isNotEmpty() }
                                            }
                                        },
                                        leadingIcon = { ServiceBrandIcon(brand = brand, size = 18.dp) },
                                        label = { Text(if (isAr) brand.labelAr else brand.labelEn, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("pw_brand_${brand.id}")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text(pick(isAr, "اسم المستخدم *", "Username *"), fontSize = 13.sp) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().revealPasswordEditorField().testTag("pw_user_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(pick(isAr, "كلمة المرور *", "Password *"), fontSize = 13.sp) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { dialogToolbar.hide(); showPassword = !showPassword }) {
                                            Icon(imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = pick(isAr, "إظهار كلمة المرور", "Show password"))
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(0.62f).revealPasswordEditorField().semantics { password() }.testTag("pw_secret_input")
                                )
                                Surface(
                                    onClick = { dialogToolbar.hide(); password = generatePassword(); showPassword = false },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.weight(0.38f).heightIn(min = 56.dp).testTag("pw_generate_button")
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                                        Text(pick(isAr, "مولّد كلمة المرور", "Password generator"), fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
                                        Text(pick(isAr, "توليد", "Generate"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = siteUrl,
                                onValueChange = { siteUrl = it; suggestedUrl = null },
                                label = { Text(pick(isAr, "الرابط", "Website URL"), fontSize = 13.sp) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().revealPasswordEditorField().testTag("pw_url_input")
                            )
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(pick(isAr, "ملاحظات", "Notes"), fontSize = 13.sp) },
                                minLines = 4,
                                maxLines = 6,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, textAlign = if (isAr) TextAlign.End else TextAlign.Start),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 116.dp).revealPasswordEditorField().testTag("pw_notes_input")
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Keep the focused field visible as the dialog's keyboard insets change. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.revealPasswordEditorField(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(focused, imeBottom) {
        if (focused) requester.bringIntoView()
    }
    return this.bringIntoViewRequester(requester).onFocusChanged { focused = it.isFocused }
}

private fun generatePassword(length: Int = 18): String {
    val random = SecureRandom()
    val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    val lower = "abcdefghijkmnopqrstuvwxyz"
    val digits = "23456789"
    val symbols = "!@#$%&*+-_?"
    val alphabet = upper + lower + digits + symbols
    val chars = CharArray(length.coerceAtLeast(12))
    chars[0] = upper[random.nextInt(upper.length)]
    chars[1] = lower[random.nextInt(lower.length)]
    chars[2] = digits[random.nextInt(digits.length)]
    chars[3] = symbols[random.nextInt(symbols.length)]
    for (index in 4 until chars.size) chars[index] = alphabet[random.nextInt(alphabet.length)]
    for (index in chars.lastIndex downTo 1) {
        val swapIndex = random.nextInt(index + 1)
        val value = chars[index]
        chars[index] = chars[swapIndex]
        chars[swapIndex] = value
    }
    return String(chars)
}
