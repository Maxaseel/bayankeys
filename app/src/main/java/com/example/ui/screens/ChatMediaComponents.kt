package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import com.example.ui.ChatAttachment
import com.example.ui.isTextChatAttachment
import com.example.ui.readChatTextAttachment
import com.example.ui.resolveChatImageModel
import com.example.ui.saveChatImageToDownloads
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
internal fun GeneratedChatImageCard(source: String, label: String, isAr: Boolean) {
    var showPreview by remember(source) { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChatImageSurface(
                source = source,
                mimeHint = null,
                label = label,
                isAr = isAr,
                modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp, max = 460.dp)
                    .clip(RoundedCornerShape(12.dp)).clickable { showPreview = true }
            )
            ChatImageSaveButton(source, null, isAr, Modifier.align(Alignment.End))
        }
    }
    if (showPreview) ChatImagePreviewDialog(source, null, label, isAr) { showPreview = false }
}

@Composable
internal fun ChatMediaAttachmentRow(attachment: ChatAttachment, isAr: Boolean) {
    var showImagePreview by remember(attachment.uri) { mutableStateOf(false) }
    var showTextPreview by remember(attachment.uri) { mutableStateOf(false) }
    when {
        attachment.isImage -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ChatImageSurface(
                    source = attachment.uri.toString(),
                    mimeHint = attachment.mimeType,
                    label = attachment.name,
                    isAr = isAr,
                    modifier = Modifier.size(150.dp).clip(RoundedCornerShape(12.dp))
                        .clickable { showImagePreview = true }
                )
                Text(attachment.name, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (showImagePreview) {
                ChatImagePreviewDialog(attachment.uri.toString(), attachment.mimeType, attachment.name, isAr) {
                    showImagePreview = false
                }
            }
        }
        isTextChatAttachment(attachment) -> {
            Surface(
                onClick = { showTextPreview = true },
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(attachment.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall)
                        Text(if (attachment.sizeBytes > 0) formatChatBytes(attachment.sizeBytes)
                            else pick(isAr, "ملف نصي · اضغط للفتح", "Text file · tap to open"),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (showTextPreview) TextFileViewerDialog(attachment, isAr) { showTextPreview = false }
        }
        else -> Column {
            Text("${attachment.name} · ${formatChatBytes(attachment.sizeBytes)}", fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            attachment.extractedText?.takeIf { it.startsWith("[تنبيه:") }?.let {
                Text(pick(isAr, "تعذرت قراءة محتوى الملف", "Could not read the file contents"),
                    fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
internal fun ChatTextFileLinkCard(source: String, name: String, isAr: Boolean) {
    val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val mime = when (extension) {
        "json" -> "application/json"
        "xml" -> "application/xml"
        "csv" -> "text/csv"
        "html", "htm" -> "text/html"
        else -> "text/plain"
    }
    val attachment = remember(source, name) {
        ChatAttachment(Uri.parse(source), name.take(120), mime, 0L)
    }
    var showViewer by remember(source) { mutableStateOf(false) }
    Surface(
        onClick = { showViewer = true },
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                Text(pick(isAr, "ملف نصي · اضغط للفتح", "Text file · tap to open"),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (showViewer) TextFileViewerDialog(attachment, isAr) { showViewer = false }
}

@Composable
private fun ChatImageSurface(
    source: String,
    mimeHint: String?,
    label: String,
    isAr: Boolean,
    modifier: Modifier
) {
    val context = LocalContext.current
    var model by remember(source) { mutableStateOf<Any?>(null) }
    var resolveError by remember(source) { mutableStateOf(false) }
    var painterState by remember(source) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    LaunchedEffect(source) {
        resolveError = false
        model = null
        val result = withContext(Dispatchers.IO) {
            runCatching { resolveChatImageModel(context, source) }
        }
        result.onSuccess { model = it }.onFailure { resolveError = true }
    }
    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = label,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                onState = { painterState = it },
                modifier = Modifier.fillMaxSize()
            )
        }
        when {
            resolveError || painterState is AsyncImagePainter.State.Error -> ImageProblem(isAr)
            model == null || painterState is AsyncImagePainter.State.Loading || painterState == AsyncImagePainter.State.Empty ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                    Text(pick(isAr, "جارٍ تحميل الصورة…", "Loading image…"),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
        }
    }
}

@Composable
private fun ImageProblem(isAr: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(16.dp)) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Text(pick(isAr, "تعذر تحميل الصورة", "Could not load image"),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ChatImageSaveButton(source: String, mimeHint: String?, isAr: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember(source) { mutableStateOf(false) }
    val startSave: () -> Unit = {
        if (!saving) {
            saving = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { saveChatImageToDownloads(context, source, mimeHint) }
                }
                saving = false
                val message = result.fold(
                    onSuccess = { path -> pick(isAr, "حُفظت الصورة في $path", "Image saved to $path") },
                    onFailure = { error ->
                        val reason = error.message?.takeIf(String::isNotBlank)
                        if (reason == null) pick(isAr, "تعذر حفظ الصورة", "Could not save image")
                        else pick(isAr, "تعذر حفظ الصورة: $reason", "Could not save image: $reason")
                    }
                )
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }
    val latestStartSave = rememberUpdatedState(startSave)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) latestStartSave.value()
        else Toast.makeText(context, pick(isAr, "يلزم إذن التخزين لحفظ الصورة", "Storage permission is needed to save the image"), Toast.LENGTH_LONG).show()
    }
    OutlinedButton(
        onClick = {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
            ) permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else startSave()
        },
        enabled = !saving,
        modifier = modifier
    ) {
        if (saving) LinearProgressIndicator(modifier = Modifier.width(22.dp))
        else Icon(Icons.Rounded.Download, contentDescription = null)
        Spacer(Modifier.width(7.dp))
        Text(if (saving) pick(isAr, "جارٍ الحفظ…", "Saving…") else pick(isAr, "حفظ في Downloads", "Save to Downloads"))
    }
}

@Composable
private fun ChatImagePreviewDialog(source: String, mimeHint: String?, label: String, isAr: Boolean, onClose: () -> Unit) {
    var scale by remember(source) { mutableStateOf(1f) }
    var pan by remember(source) { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 5f)
        val ratio = if (scale == 0f) 1f else nextScale / scale
        scale = nextScale
        pan = if (nextScale == 1f) Offset.Zero else pan * ratio + panChange
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize().padding(12.dp), shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall)
                    ChatImageSaveButton(source, mimeHint, isAr)
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = pick(isAr, "إغلاق المعاينة", "Close preview"))
                    }
                }
                ChatImageSurface(
                    source = source,
                    mimeHint = mimeHint,
                    label = label,
                    isAr = isAr,
                    modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .transformable(transformState)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = pan.x
                            translationY = pan.y
                            transformOrigin = TransformOrigin.Center
                        }
                )
            }
        }
    }
}

@Composable
private fun TextFileViewerDialog(attachment: ChatAttachment, isAr: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    var content by remember(attachment.uri) { mutableStateOf<String?>(null) }
    var loadError by remember(attachment.uri) { mutableStateOf(false) }
    LaunchedEffect(attachment.uri) {
        content = null
        loadError = false
        val result = withContext(Dispatchers.IO) {
            runCatching { readChatTextAttachment(context, attachment) }
        }
        result.onSuccess { content = it }.onFailure { loadError = true }
    }
    val text = content.orEmpty()
    val direction = remember(text) {
        if (Regex("[\\u0590-\\u08FF]").containsMatchIn(text)) LayoutDirection.Rtl else LayoutDirection.Ltr
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize().padding(12.dp), shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(attachment.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall)
                    IconButton(onClick = {
                        if (text.isNotEmpty()) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText(attachment.name, text))
                            Toast.makeText(context, pick(isAr, "تم نسخ النص", "Text copied"), Toast.LENGTH_SHORT).show()
                        }
                    }, enabled = text.isNotEmpty()) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = pick(isAr, "نسخ النص", "Copy text"))
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = pick(isAr, "إغلاق العارض", "Close viewer"))
                    }
                }
                when {
                    content != null -> androidx.compose.runtime.CompositionLocalProvider(
                        LocalLayoutDirection provides direction
                    ) {
                        if (text.isEmpty()) {
                            Text(pick(isAr, "الملف فارغ", "The file is empty"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            SelectionContainer {
                                Text(text, modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp))
                                    .padding(12.dp), color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp), textAlign = TextAlign.Start)
                            }
                        }
                    }
                    loadError -> Text(pick(isAr, "تعذرت قراءة الملف النصي أو أن حجمه غير متاح.",
                        "Could not read the text file."), color = MaterialTheme.colorScheme.error)
                    else -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

private fun formatChatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "${bytes / (1024 * 1024)} MB"
}

private fun pick(isAr: Boolean, arabic: String, english: String): String = if (isAr) arabic else english
