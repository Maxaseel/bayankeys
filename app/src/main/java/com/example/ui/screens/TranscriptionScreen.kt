package com.example.ui.screens

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TranscriptionHistoryEntity
import com.example.ui.AppStrings.pick
import com.example.ui.TranscriptionUiState
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TranscriptionScreen(
    isAr: Boolean,
    state: TranscriptionUiState,
    onSelectFile: (android.net.Uri, String, Long, Long?) -> Unit,
    onTranscribe: () -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onSelectHistory: (Long) -> Unit,
    onSetMaxWordsPerLine: (Int) -> Unit,
    onOpenProviderSettings: () -> Unit,
    onChatWithTranscript: (String, String) -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val current = state.currentTranscript
    val transcript = current?.transcript.orEmpty()
    val srt = state.currentSrt.orEmpty()
    val fileName = current?.originalName ?: state.selectedFileName.orEmpty()
    val baseName = fileName.substringBeforeLast('.', fileName).ifBlank { "transcript" }

    val openAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val metadata = withContext(Dispatchers.IO) {
                        val resolver = context.contentResolver
                        var name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "audio"
                        var size = -1L
                        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                                if (nameIndex >= 0) cursor.getString(nameIndex)?.takeIf(String::isNotBlank)?.let { name = it }
                                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                            }
                        }
                        val duration = runCatching {
                            MediaMetadataRetriever().let { retriever ->
                                try {
                                    retriever.setDataSource(context, uri)
                                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                                } finally { retriever.release() }
                            }
                        }.getOrNull()
                        Triple(name, size, duration)
                    }
                    runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    onSelectFile(uri, metadata.first, metadata.second, metadata.third)
                } catch (_: Exception) {
                    Toast.makeText(context, pick(isAr, "تعذر قراءة الملف المحدد", "Could not read the selected file"), Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val saveTxt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(transcript) }
                    ?: error("Unable to open output")
            }.isSuccess
            Toast.makeText(context, pick(isAr, if (saved) "تم حفظ الملف" else "تعذر حفظ الملف", if (saved) "File saved" else "Could not save file"), Toast.LENGTH_LONG).show()
        }
    }
    val saveSrt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/x-subrip")) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(srt) }
                    ?: error("Unable to open output")
            }.isSuccess
            Toast.makeText(context, pick(isAr, if (saved) "تم حفظ ملف الترجمة" else "تعذر حفظ ملف الترجمة", if (saved) "Subtitle saved" else "Could not save subtitle"), Toast.LENGTH_LONG).show()
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 760.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(13.dp).size(30.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(pick(isAr, "التفريغ الصوتي", "Audio transcription"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(pick(isAr, "حوّل التسجيلات إلى نص واضح، واحفظ التفريغ أو تابع الحوار معه.", "Turn recordings into clear text, save your transcript, or chat with it."), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(pick(isAr, "ملف الصوت أو الفيديو", "Audio or video file"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(pick(isAr, "لن يُرفع الملف إلى Deepgram إلا بعد ضغط «ابدأ التفريغ». الحفظ والمشاركة لا يحدثان إلا بطلبك.", "Your media is uploaded to Deepgram only after you tap Start transcription. Saving and sharing are always user-triggered."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { openAudio.launch(arrayOf("audio/*", "video/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.AudioFile, null); Spacer(Modifier.width(8.dp)); Text(pick(isAr, "اختيار ملف", "Choose a file"))
                    }
                    if (state.selectedUri != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.InsertDriveFile, null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f)) {
                                Text(state.selectedFileName.orEmpty(), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(listOf(state.selectedFileSizeBytes?.let(::formatBytes), state.selectedDurationMs?.let(::formatDuration)).filterNotNull().joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (!state.hasSavedApiKey) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(pick(isAr, "أضف مفتاح Deepgram من إعدادات المزوّد قبل التفريغ.", "Add a Deepgram key in provider settings before transcribing."), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSecondaryContainer)
                                OutlinedButton(onClick = onOpenProviderSettings) { Text(pick(isAr, "الإعدادات", "Settings")) }
                            }
                        }
                    }
                    Button(onClick = onTranscribe, enabled = state.selectedUri != null && state.hasSavedApiKey && !state.isTranscribing, modifier = Modifier.fillMaxWidth()) {
                        if (state.isTranscribing) LinearProgressIndicator(Modifier.width(26.dp)) else Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(8.dp)); Text(pick(isAr, "ابدأ التفريغ", "Start transcription"))
                    }
                    if (state.isTranscribing) {
                        if (state.uploadProgress != null) LinearProgressIndicator(progress = { state.uploadProgress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth()) else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        if (state.uploadProgress != null && state.uploadProgress >= 1f) {
                            Text(pick(isAr, "اكتمل الرفع؛ جارٍ تحليل الصوت…", "Upload complete; processing audio…"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    state.errorMessage?.takeIf(String::isNotBlank)?.let { error ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                            Row(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(localizedTranscriptionMessage(error, isAr), Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
                                IconButton(onClick = onClearMessage) { Icon(Icons.Rounded.Close, pick(isAr, "إغلاق", "Dismiss"), tint = MaterialTheme.colorScheme.onErrorContainer) }
                            }
                        }
                    }
                }
            }
            if (transcript.isNotBlank()) {
                ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(pick(isAr, "نتيجة التفريغ", "Transcript"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val language = current?.language?.takeIf { it.isNotBlank() } ?: "—"
                            Text(pick(isAr, "اللغة: $language", "Language: $language"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(current?.createdAt ?: System.currentTimeMillis())), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            SelectionContainer { Text(transcript, Modifier.fillMaxWidth().height(220.dp).verticalScroll(rememberScrollState()).padding(14.dp), style = MaterialTheme.typography.bodyLarge) }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(pick(isAr, "الحد الأقصى للكلمات في السطر: ${state.maxWordsPerLine}", "Maximum words per line: ${state.maxWordsPerLine}"), style = MaterialTheme.typography.labelLarge)
                            Slider(value = state.maxWordsPerLine.toFloat().coerceIn(1f, 20f), onValueChange = { onSetMaxWordsPerLine(it.toInt().coerceIn(1, 20)) }, valueRange = 1f..20f, steps = 18)
                        }
                        if (srt.isNotBlank()) {
                            Text(pick(isAr, "معاينة SRT", "SRT preview"), style = MaterialTheme.typography.titleMedium)
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(srt.take(1400), Modifier.fillMaxWidth().height(120.dp).verticalScroll(rememberScrollState()).padding(12.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(transcript)); scope.launch { snackbar.showSnackbar(pick(isAr, "تم نسخ النص", "Transcript copied")) } }) { Icon(Icons.Rounded.ContentCopy, null); Spacer(Modifier.width(6.dp)); Text(pick(isAr, "نسخ", "Copy")) }
                            OutlinedButton(onClick = { saveTxt.launch("$baseName.txt") }) { Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(6.dp)); Text("TXT") }
                            OutlinedButton(onClick = { val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, transcript); context.startActivity(Intent.createChooser(intent, pick(isAr, "مشاركة التفريغ", "Share transcript"))) }) { Icon(Icons.Rounded.Share, null); Spacer(Modifier.width(6.dp)); Text(pick(isAr, "مشاركة", "Share")) }
                            if (srt.isNotBlank()) OutlinedButton(onClick = { saveSrt.launch("$baseName.srt") }) { Icon(Icons.Rounded.Subtitles, null); Spacer(Modifier.width(6.dp)); Text("SRT") }
                            Button(onClick = { onChatWithTranscript(current?.originalName ?: fileName, transcript) }) { Icon(Icons.Rounded.ChatBubbleOutline, null); Spacer(Modifier.width(6.dp)); Text(pick(isAr, "دردشة مع النص", "Chat with transcript")) }
                        }
                    }
                }
            }
            ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(pick(isAr, "سجل التفريغ", "Transcription history"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    }
                    if (state.history.isEmpty()) Text(pick(isAr, "لا توجد تفريغات سابقة بعد.", "Your previous transcripts will appear here."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else state.history.sortedByDescending { it.createdAt }.forEach { item ->
                        HistoryRow(
                            item = item,
                            isAr = isAr,
                            onSelect = { onSelectHistory(item.id) },
                            onDelete = { onDeleteHistory(item.id) },
                            onChat = { onChatWithTranscript(item.originalName, item.transcript) }
                        )
                    }
                }
            }
            SnackbarHost(snackbar)
        }
    }
}

@Composable
private fun HistoryRow(item: TranscriptionHistoryEntity, isAr: Boolean, onSelect: () -> Unit, onDelete: () -> Unit, onChat: () -> Unit) {
    Card(onClick = onSelect, shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.originalName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val language = item.language.takeIf { it.isNotBlank() } ?: pick(isAr, "لغة غير محددة", "Language undetected")
                Text("$language · ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.createdAt))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(item.transcript.take(100), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onChat) { Icon(Icons.Rounded.ChatBubbleOutline, pick(isAr, "دردشة مع النص", "Chat with transcript"), tint = MaterialTheme.colorScheme.primary) }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, pick(isAr, "حذف", "Delete"), tint = MaterialTheme.colorScheme.error) }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
