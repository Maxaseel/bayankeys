package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.ContextCompat
import com.example.ui.TranscriptionPhase
import com.example.ui.components.common.ExpandedTextEditor

import com.example.ui.components.common.BayanCard
import com.example.ui.components.common.BayanIconTile
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.dp
import com.example.data.local.TranscriptionHistoryEntity
import com.example.ui.AppStrings.pick
import com.example.ui.TranscriptionUiState
import com.example.ui.TranscriptionInputFile
import com.example.ui.ChatAttachment
import java.text.DateFormat
import java.util.Date
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TranscriptionScreen(
    isAr: Boolean,
    state: TranscriptionUiState,
    onSelectFiles: (List<TranscriptionInputFile>) -> Unit,
    onTranscribe: () -> Unit,
    onRetryFailed: () -> Unit,
    onCancelBatch: () -> Unit,
    onIdentifySpeakers: (Boolean) -> Unit,
    onSetLanguage: (String?) -> Unit,
    onSetSmartFormat: (Boolean) -> Unit,
    onSetPunctuate: (Boolean) -> Unit,
    onSetParagraphs: (Boolean) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onRenameSpeaker: (Int, String) -> Unit,
    onSaveCueTiming: (Int, Long, Long) -> Boolean,
    onSaveCueText: (Int, String) -> Boolean,
    onResetCueTimings: () -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onSelectHistory: (Long) -> Unit,
    onSetMaxWordsPerLine: (Int) -> Unit,
    onSaveEditedTranscript: (Long, String) -> Unit,
    onSaveCorrectedAlternative: (Long, String) -> Unit,
    onDiscardCorrectedAlternative: () -> Unit,
    onCorrectedAlternativeSaveAcknowledged: () -> Unit,
    onOpenProviderSettings: () -> Unit,
    onChatWithTranscript: (String, String) -> Unit,
    onProofreadTranscript: (Long, String, ChatAttachment) -> Unit,
    onClearMessage: () -> Unit,
    onCompletionNoticeConsumed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val current = state.currentTranscript
    val transcript = current?.transcript.orEmpty()
    val srt = state.currentSrt.orEmpty()
    val showBatchActions = state.isTranscribing || state.batch.any {
        it.phase == TranscriptionPhase.READY || it.phase == TranscriptionPhase.FAILED || it.phase == TranscriptionPhase.CANCELLED
    }
    val fileName = current?.originalName ?: state.selectedFiles.firstOrNull()?.name.orEmpty()
    val baseName = fileName.substringBeforeLast('.', fileName).ifBlank { "transcript" }
    var searchQuery by remember(current?.id) { mutableStateOf("") }
    var activeMatchIndex by remember(current?.id) { mutableStateOf(0) }
    var isEditing by remember(current?.id) { mutableStateOf(false) }
    var editedText by remember(current?.id, transcript) { mutableStateOf(TextFieldValue(transcript)) }
    var editorExpanded by remember(current?.id) { mutableStateOf(false) }
    var restoreEditorFocus by remember(current?.id) { mutableStateOf(false) }
    val compactEditorFocus = remember(current?.id) { FocusRequester() }
    LaunchedEffect(editorExpanded, restoreEditorFocus, isEditing) {
        if (!editorExpanded && restoreEditorFocus && isEditing) {
            withFrameNanos { }
            compactEditorFocus.requestFocus()
            restoreEditorFocus = false
        }
    }
    var selectedTab by rememberSaveable { mutableStateOf(if (current != null) 1 else 0) }
    val pageScroll = rememberScrollState()
    LaunchedEffect(selectedTab) { pageScroll.scrollTo(0) }
    LaunchedEffect(state.reviewSaveError) { if (state.reviewSaveError) pageScroll.animateScrollTo(0) }
    var historyQuery by rememberSaveable { mutableStateOf("") }
    var historySort by rememberSaveable { mutableStateOf(0) }
    var historySortOpen by remember { mutableStateOf(false) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var historyExportSelectionMode by remember { mutableStateOf(false) }
    var selectedHistoryIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showTranscriptSearch by remember(current?.id) { mutableStateOf(false) }
    var showResultActions by remember(current?.id) { mutableStateOf(false) }
    var showTimings by remember(current?.id) { mutableStateOf(false) }
    var showSrtPreview by remember(current?.id) { mutableStateOf(false) }
    var showSrtOptions by rememberSaveable(current?.id) { mutableStateOf(false) }
    var showInputOptions by rememberSaveable { mutableStateOf(false) }
    var previewFile by remember(state.selectedFiles) { mutableStateOf<Uri?>(state.selectedFiles.firstOrNull()?.uri) }
    var recording by remember { mutableStateOf(false) }
    var showTimingReset by remember { mutableStateOf(false) }
    var translateSrtSource by remember { mutableStateOf<Int?>(null) }
    var pendingDelete by remember { mutableStateOf<TranscriptionHistoryEntity?>(null) }
    val historyItems = remember(state.history, historyQuery, historySort, favoritesOnly) {
        filterTranscriptionHistory(state.history, historyQuery, historySort, favoritesOnly)
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var requestedNotifications by rememberSaveable { mutableStateOf(false) }
    fun startTranscription(retry: Boolean) {
        if (retry) onRetryFailed() else onTranscribe()
        if (Build.VERSION.SDK_INT >= 33 && !requestedNotifications &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestedNotifications = true
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(state.completedTranscriptId) {
        if (state.completedTranscriptId == null) return@LaunchedEffect
        selectedTab = 1
        Toast.makeText(
            context,
            if (state.completedTranscriptCount < state.completedFileCount) {
                pick(isAr, "اكتمل تفريغ ${state.completedTranscriptCount} من ${state.completedFileCount} ملفات؛ حُفظت النتائج في السجل", "Transcribed ${state.completedTranscriptCount} of ${state.completedFileCount} files; results were saved to history")
            } else if (state.completedTranscriptCount > 1) {
                pick(isAr, "اكتملت الملفات وحُفظت ${state.completedTranscriptCount} نتائج في السجل", "Transcribed ${state.completedTranscriptCount} files and saved them to history")
            } else {
                pick(isAr, "اكتمل التفريغ وحُفظ في السجل", "Transcription complete and saved to history")
            },
            Toast.LENGTH_SHORT
        ).show()
        onCompletionNoticeConsumed()
    }
    LaunchedEffect(state.correctedTranscriptSaved) {
        if (state.correctedTranscriptSaved) {
            snackbar.showSnackbar(pick(isAr, "تم حفظ النسخة المصححة في سجل التفريغ", "Corrected copy saved to transcription history"))
            onCorrectedAlternativeSaveAcknowledged()
        }
    }
    val matches = remember(transcript, searchQuery) {
        if (searchQuery.isBlank()) emptyList() else Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(transcript).toList()
    }
    val transcriptScrollState = rememberScrollState()
    var transcriptLayout by remember(current?.id) { mutableStateOf<TextLayoutResult?>(null) }
    LaunchedEffect(matches, activeMatchIndex, transcriptLayout) {
        val match = matches.getOrNull(activeMatchIndex)
        val layout = transcriptLayout
        if (match != null && layout != null) {
            val line = layout.getLineForOffset(match.range.first)
            transcriptScrollState.animateScrollTo(layout.getLineTop(line).toInt().coerceAtLeast(0))
        }
    }
    if (activeMatchIndex >= matches.size) activeMatchIndex = (matches.size - 1).coerceAtLeast(0)
    val highlightedTranscript = buildAnnotatedString {
        var cursor = 0
        matches.forEachIndexed { index, match ->
            append(transcript.substring(cursor, match.range.first))
            withStyle(SpanStyle(background = if (index == activeMatchIndex) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer)) {
                append(transcript.substring(match.range))
            }
            cursor = match.range.last + 1
        }
        append(transcript.substring(cursor))
    }

    val openAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                try {
                    val files = withContext(Dispatchers.IO) {
                        uris.mapNotNull { uri ->
                            runCatching {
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
                                TranscriptionInputFile(uri, name, size, duration)
                            }.getOrNull()
                        }
                    }
                    files.forEach { file ->
                        runCatching { context.contentResolver.takePersistableUriPermission(file.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    }
                    if (files.isNotEmpty()) onSelectFiles(files)
                    else Toast.makeText(context, pick(isAr, "تعذر قراءة الملفات المحددة", "Could not read the selected files"), Toast.LENGTH_LONG).show()
                } catch (_: Exception) {
                    Toast.makeText(context, pick(isAr, "تعذر قراءة الملفات المحددة", "Could not read the selected files"), Toast.LENGTH_LONG).show()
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
            showSrtOptions = false
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(srt) }
                    ?: error("Unable to open output")
            }.isSuccess
            Toast.makeText(context, pick(isAr, if (saved) "تم حفظ ملف الترجمة" else "تعذر حفظ ملف الترجمة", if (saved) "Subtitle saved" else "Could not save subtitle"), Toast.LENGTH_LONG).show()
        }
    }
    val exportTextFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null) {
            val selected = state.history.filter { it.id in selectedHistoryIds }
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        runCatching {
                            context.contentResolver.takePersistableUriPermission(
                                treeUri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                        }
                        val parent = DocumentsContract.buildDocumentUriUsingTree(
                            treeUri,
                            DocumentsContract.getTreeDocumentId(treeUri)
                        )
                        val usedNames = mutableSetOf<String>()
                        var written = 0
                        var failed = 0
                        selected.forEach { item ->
                            val base = item.originalName.substringBeforeLast('.', item.originalName)
                                .replace(Regex("[^\\p{L}\\p{N}._-]"), "_")
                                .ifBlank { "transcript" }
                            var name = "$base.txt"
                            if (!usedNames.add(name.lowercase())) {
                                name = "${base}_${item.id}.txt"
                                usedNames.add(name.lowercase())
                            }
                            val saved = runCatching {
                                val document = DocumentsContract.createDocument(context.contentResolver, parent, "text/plain", name)
                                    ?: error("Could not create $name")
                                context.contentResolver.openOutputStream(document, "wt")?.bufferedWriter(Charsets.UTF_8)?.use {
                                    it.write(item.transcript)
                                } ?: error("Could not write $name")
                            }.isSuccess
                            if (saved) written++ else failed++
                        }
                        written to failed
                    }.getOrElse { 0 to selected.size }
                }
                val message = if (result.second == 0) {
                    pick(isAr, "تم حفظ ${result.first} ملفات TXT", "Saved ${result.first} TXT files")
                } else {
                    pick(isAr, "تم حفظ ${result.first} وتعذر حفظ ${result.second} ملفات", "Saved ${result.first}; failed to save ${result.second} files")
                }
                Toast.makeText(context, message, if (result.second == 0) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
                if (result.second == 0) {
                    selectedHistoryIds = emptySet()
                    historyExportSelectionMode = false
                    selectedTab = 2
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().testTag("transcription_page").verticalScroll(pageScroll).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp), horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 760.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            TranscriptionHeader(isAr, state.isTranscribing)
            TranscriptionNavigation(isAr, selectedTab, onSelect = { selectedTab = it })
            if (selectedTab == 0) {
                TranscriptionPanel {
                    TranscriptionSectionTitle(Icons.Rounded.CloudUpload,
                        pick(isAr, "أضف تسجيلاً", "Add a recording"),
                        pick(isAr, "اختر ملفاً صوتياً أو فيديو، أو سجّل صوتك مباشرة.", "Choose audio or video, or record your voice."))
                    Button(
                        enabled = !state.isTranscribing && !recording,
                        onClick = { openAudio.launch(arrayOf("audio/*", "video/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AudioFile, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                        Text(pick(isAr, "اختيار ملفات", "Choose files"))
                    }
                    TranscriptionRecorder(isAr, !state.isTranscribing, onRecordingChanged = { recording = it }) {
                        onSelectFiles(listOf(it) + state.selectedFiles)
                    }
                    Text(pick(isAr, "يُرفع الصوت عند بدء التفريغ فقط.", "Audio is uploaded only when transcription starts."),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (showBatchActions) {
                    TranscriptionPanel {
                    if (state.isTranscribing) {
                        OutlinedButton(onClick = onCancelBatch, modifier = Modifier.fillMaxWidth()) {
                            Text(pick(isAr, "إلغاء التفريغ", "Cancel transcription"))
                        }
                    } else {
                        if (state.batch.any { it.phase == TranscriptionPhase.READY }) Button(
                            enabled = state.hasSavedApiKey && !recording, onClick = { startTranscription(false) }, modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                            Text(pick(isAr, "ابدأ التفريغ", "Start transcription"))
                        }
                        if (state.batch.any { it.phase == TranscriptionPhase.FAILED || it.phase == TranscriptionPhase.CANCELLED }) OutlinedButton(
                            enabled = state.hasSavedApiKey && !recording, onClick = { startTranscription(true) }, modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Refresh, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                            Text(pick(isAr, "أعد محاولة الملفات غير المكتملة", "Retry unfinished files"))
                        }
                    }
                        if (!state.hasSavedApiKey && !state.isTranscribing) {
                            Text(pick(isAr, "أضف مفتاح Deepgram لتفعيل التفريغ.", "Add a Deepgram key to enable transcription."),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = onOpenProviderSettings) { Text(pick(isAr, "إعداد مفتاح Deepgram", "Set up Deepgram")) }
                        }
                    }
                }
                if (!state.isTranscribing && state.selectedFiles.isNotEmpty()) {
                    TranscriptionPanel {
                        TranscriptionSectionTitle(Icons.Rounded.PlayArrow, pick(isAr, "استمع قبل البدء", "Preview audio"),
                            previewFile?.let { uri -> state.selectedFiles.firstOrNull { it.uri == uri }?.name }.orEmpty())
                        TranscriptionPlayback(previewFile, isAr)
                    }
                }
                if (state.batch.isNotEmpty()) {
                    TranscriptionPanel {
                        TranscriptionSectionTitle(Icons.Rounded.AudioFile, pick(isAr, "الملفات المحددة", "Selected files"),
                            pick(isAr, "تابع حالة كل ملف", "Track each file"))
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.batch, key = { it.file.uri.toString() }) { item ->
                                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium) {
                                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(item.file.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (item.transcriptId != null) TextButton(onClick = {
                                                onSelectHistory(item.transcriptId); selectedTab = 1
                                            }) { Text(pick(isAr, "النتيجة", "Result")) }
                                            else if (!state.isTranscribing) TextButton(onClick = { previewFile = item.file.uri }) {
                                                Text(pick(isAr, "استماع", "Preview"))
                                            }
                                        }
                                        val phase = when (item.phase) {
                                            TranscriptionPhase.READY -> pick(isAr, "جاهز", "Ready")
                                            TranscriptionPhase.QUEUED -> pick(isAr, "في الانتظار", "Queued")
                                            TranscriptionPhase.UPLOADING -> pick(isAr, "جارٍ الرفع", "Uploading")
                                            TranscriptionPhase.PROCESSING -> pick(isAr, "جارٍ التحليل", "Processing")
                                            TranscriptionPhase.DONE -> pick(isAr, "اكتمل", "Complete")
                                            TranscriptionPhase.FAILED -> pick(isAr, "تعذر التفريغ", "Failed")
                                            TranscriptionPhase.CANCELLED -> pick(isAr, "أُلغي", "Cancelled")
                                        }
                                        Text(phase, style = MaterialTheme.typography.labelMedium,
                                            color = if (item.phase == TranscriptionPhase.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                                        if (item.phase == TranscriptionPhase.UPLOADING || item.phase == TranscriptionPhase.PROCESSING) {
                                            val progress = item.progress
                                            if (item.phase == TranscriptionPhase.UPLOADING && progress != null)
                                                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                                            else LinearProgressIndicator(Modifier.fillMaxWidth())
                                        }
                                        item.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                                    }
                                }
                            }
                        }
                    }
                }
                TranscriptionPanel {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tune, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(pick(isAr, "إعدادات التفريغ", "Transcription settings"),
                            Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { showInputOptions = !showInputOptions }) {
                            Text(if (showInputOptions) pick(isAr, "طي", "Hide") else pick(isAr, "الخيارات", "Options"))
                        }
                    }
                    if (showInputOptions) {
                        AudioLanguageFormattingOptions(isAr, state, onSetLanguage, onSetSmartFormat, onSetPunctuate, onSetParagraphs)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = state.identifySpeakers, onCheckedChange = onIdentifySpeakers, enabled = !state.isTranscribing)
                            Text(pick(isAr, "فصل المتحدثين (Deepgram)", "Identify speakers (Deepgram)"))
                        }
                        if (state.isTranscribing) Text(
                            pick(isAr, "تُطبّق تغييرات اللغة والتنسيق على التفريغ التالي.", "Language and formatting changes apply to the next transcription."),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!state.hasSavedApiKey && !showBatchActions) {
                        Text(pick(isAr, "أضف مفتاح Deepgram لبدء التفريغ.", "Add a Deepgram key to start transcription."),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = onOpenProviderSettings) { Text(pick(isAr, "إعداد مفتاح Deepgram", "Set up Deepgram")) }
                    }
                    state.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onClearMessage) { Text(pick(isAr, "إغلاق", "Dismiss")) }
                    }
                }
                TextButton(onClick = { translateSrtSource = 0 }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(Icons.Rounded.Subtitles, null, Modifier.size(19.dp)); Spacer(Modifier.width(8.dp))
                    Text(pick(isAr, "ترجمة ملف SRT", "Translate an SRT file"))
                }
            }
            if (selectedTab == 1 && transcript.isBlank()) {
                TranscriptionEmptyState(Icons.Rounded.Description, pick(isAr, "لا توجد نتيجة بعد", "No transcript yet"),
                    pick(isAr, "اختر تسجيلاً وابدأ التفريغ، أو افتح نتيجة من السجل.", "Choose a recording to transcribe, or open a result from history."))
            }
            if (selectedTab == 1 && transcript.isNotBlank()) {
                if (state.reviewSaveError) {
                    Text(pick(isAr, "تعذّر حفظ تعديل المقطع. يمكنك نسخ النص وإعادة المحاولة.",
                        "Could not save the caption. You can copy the text and try again."), color = MaterialTheme.colorScheme.error)
                    state.unsavedCueText?.let { unsaved ->
                        TextButton(onClick = { clipboard.setText(AnnotatedString(unsaved)) }) {
                            Text(pick(isAr, "نسخ النص غير المحفوظ", "Copy unsaved text"))
                        }
                    }
                    TextButton(onClick = onClearMessage) { Text(pick(isAr, "إغلاق", "Dismiss")) }
                }
                TranscriptionPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        TranscriptionSectionTitle(Icons.Rounded.Description,
                            pick(isAr, "نص التفريغ", "Transcript"), fileName)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            if (!isEditing) Button(onClick = { editedText = TextFieldValue(transcript); isEditing = true }) {
                                Icon(Icons.Rounded.Edit, null); Spacer(Modifier.width(6.dp)); Text(pick(isAr, "تحرير", "Edit"))
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                showTranscriptSearch = !showTranscriptSearch
                                if (!showTranscriptSearch) { searchQuery = ""; activeMatchIndex = 0 }
                            }) { Icon(Icons.Rounded.Search, pick(isAr, "بحث في التفريغ", "Find in transcript")) }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(transcript))
                                scope.launch { snackbar.showSnackbar(pick(isAr, "تم نسخ النص", "Transcript copied")) }
                            }) { Icon(Icons.Rounded.ContentCopy, pick(isAr, "نسخ النص", "Copy transcript")) }
                            Box {
                                IconButton(onClick = { showResultActions = true }) {
                                    Icon(Icons.Rounded.MoreVert, pick(isAr, "إجراءات التفريغ", "Transcript actions"))
                                }
                                DropdownMenu(expanded = showResultActions, onDismissRequest = { showResultActions = false }) {
                                    fun dismiss() { showResultActions = false }
                                    DropdownMenuItem(text = { Text(pick(isAr, "تنزيل النص (TXT)", "Download text (TXT)")) },
                                        leadingIcon = { Icon(Icons.Rounded.Download, null) }, onClick = { dismiss(); saveTxt.launch("$baseName.txt") })
                                    DropdownMenuItem(text = { Text(pick(isAr, "مشاركة النص", "Share transcript")) },
                                        leadingIcon = { Icon(Icons.Rounded.Share, null) }, onClick = {
                                        dismiss()
                                        val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, transcript)
                                        context.startActivity(Intent.createChooser(intent, pick(isAr, "مشاركة التفريغ", "Share transcript")))
                                    })
                                    DropdownMenuItem(text = { Text(pick(isAr, "دردشة مع النص", "Chat with transcript")) },
                                        leadingIcon = { Icon(Icons.Rounded.ChatBubbleOutline, null) }, onClick = { dismiss(); onChatWithTranscript(fileName, transcript) })
                                    DropdownMenuItem(text = { Text(pick(isAr, "خيارات ملف SRT", "SRT options")) },
                                        leadingIcon = { Icon(Icons.Rounded.Tune, null) }, onClick = { dismiss(); showSrtOptions = !showSrtOptions; showSrtPreview = false })
                                    DropdownMenuItem(text = { Text(pick(isAr, "استيراد ملف SRT للترجمة", "Import SRT to translate")) },
                                        leadingIcon = { Icon(Icons.Rounded.Subtitles, null) }, onClick = { dismiss(); translateSrtSource = 0 })
                                    DropdownMenuItem(text = { Text(pick(isAr, "تصحيح القواعد", "Fix grammar")) },
                                        leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null) }, onClick = {
                                        dismiss()
                                        scope.launch {
                                            val prepared = runCatching {
                                                withContext(Dispatchers.IO) {
                                                    val folder = File(context.cacheDir, "transcription-corrections").apply { mkdirs() }
                                                    val safeName = "${baseName.replace(Regex("[^\\p{L}\\p{N}._-]"), "_")}.txt"
                                                    val file = File(folder, safeName).apply { writeText(transcript, Charsets.UTF_8) }
                                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                                    ChatAttachment(uri, safeName, "text/plain", file.length(), transcript)
                                                }
                                            }
                                            prepared.fold(
                                                onSuccess = { attachment -> current?.let { onProofreadTranscript(it.id, GRAMMAR_CORRECTION_PROMPT, attachment) } },
                                                onFailure = { Toast.makeText(context, pick(isAr, "تعذر تجهيز ملف النص", "Could not prepare the text file"), Toast.LENGTH_LONG).show() }
                                            )
                                        }
                                    })
                                }
                            }
                        }
                        if (showTranscriptSearch) OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it; activeMatchIndex = 0 },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            placeholder = { Text(pick(isAr, "ابحث في النص المفرغ", "Search transcript")) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) IconButton(onClick = { searchQuery = ""; activeMatchIndex = 0 }) {
                                    Icon(Icons.Rounded.Close, pick(isAr, "مسح البحث", "Clear search"))
                                }
                            }
                        )
                        if (searchQuery.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    if (matches.isEmpty()) pick(isAr, "لا توجد نتائج", "No matches")
                                    else pick(isAr, "${activeMatchIndex + 1} من ${matches.size}", "${activeMatchIndex + 1} of ${matches.size}"),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { if (matches.isNotEmpty()) activeMatchIndex = (activeMatchIndex - 1 + matches.size) % matches.size }, enabled = matches.isNotEmpty()) {
                                    Icon(Icons.Rounded.ArrowBack, pick(isAr, "النتيجة السابقة", "Previous match"))
                                }
                                IconButton(onClick = { if (matches.isNotEmpty()) activeMatchIndex = (activeMatchIndex + 1) % matches.size }, enabled = matches.isNotEmpty()) {
                                    Icon(Icons.Rounded.ArrowForward, pick(isAr, "النتيجة التالية", "Next match"))
                                }
                            }
                        }
                        if (isEditing) {
                            OutlinedTextField(
                                value = editedText,
                                onValueChange = { editedText = it },
                                modifier = Modifier.fillMaxWidth().height(220.dp)
                                    .focusRequester(compactEditorFocus).testTag("compact_transcript_editor"),
                                label = { Text(pick(isAr, "تحرير النص المفرغ", "Edit transcript")) },
                                trailingIcon = {
                                    IconButton(onClick = { editorExpanded = true }) {
                                        Icon(Icons.Rounded.Fullscreen, pick(isAr, "توسيع محرر التفريغ", "Expand transcript editor"))
                                    }
                                }
                            )
                            if (state.hasTimingEdits && editedText.text != transcript) {
                                Text(pick(isAr, "حفظ النص المعدّل يعيد ضبط التوقيت اليدوي.", "Saving changed text resets manual timing."),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    current?.let { onSaveEditedTranscript(it.id, editedText.text) }
                                    isEditing = false
                                }, enabled = current != null) {
                                    Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(6.dp)); Text(pick(isAr, "حفظ النسخة", "Save edited version"))
                                }
                                TextButton(onClick = { editedText = TextFieldValue(transcript); isEditing = false }) { Text(pick(isAr, "إلغاء", "Cancel")) }
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                SelectionContainer {
                                    Text(
                                        highlightedTranscript,
                                        Modifier.fillMaxWidth().height(240.dp).verticalScroll(transcriptScrollState).padding(18.dp),
                                        style = MaterialTheme.typography.bodyLarge,
                                        onTextLayout = { transcriptLayout = it }
                                    )
                                }
                            }
                        }
                        if (state.cues.isNotEmpty()) {
                            TextButton(onClick = { showTimings = !showTimings }) {
                                Text(if (showTimings) pick(isAr, "إخفاء التوقيتات", "Hide timestamps")
                                    else pick(isAr, "عرض التوقيتات", "Show timestamps"))
                            }
                        }
                        if (showTimings && current?.wordsJson in listOf("[]", "", "{}")) {
                            Text(pick(isAr, "توقيت الجمل تقديري لعدم توفر توقيت الكلمات.", "Caption timing is estimated because word timing is unavailable."),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        androidx.compose.runtime.key(current?.id) {
                            TranscriptionPlayback(
                                current?.mediaUri?.let(Uri::parse), isAr, state.cues, state.speakerNames,
                                onTimingEdit = onSaveCueTiming, onCueTextEdit = if (isEditing) null else onSaveCueText,
                                onRenameSpeaker = onRenameSpeaker, showTimings = showTimings
                            )
                        }
                        if (showSrtOptions) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(pick(isAr, "الحد الأقصى لكلمات سطر SRT: ${state.maxWordsPerLine}", "Maximum words per SRT line: ${state.maxWordsPerLine}"), style = MaterialTheme.typography.labelLarge)
                                Slider(value = state.maxWordsPerLine.toFloat().coerceIn(1f, 20f), onValueChange = { onSetMaxWordsPerLine(it.toInt().coerceIn(1, 20)) }, valueRange = 1f..20f, steps = 18, enabled = !state.hasTimingEdits)
                                if (state.hasTimingEdits) TextButton(onClick = { showTimingReset = true }) {
                                    Text(pick(isAr, "إعادة التوقيت الأصلي لتغيير عدد الكلمات", "Reset timing to change the word limit"))
                                }
                            }
                        }
                        if (showSrtOptions && srt.isNotBlank()) TextButton(onClick = { showSrtPreview = !showSrtPreview }) {
                            Text(if (showSrtPreview) pick(isAr, "إخفاء معاينة SRT", "Hide SRT preview")
                                else pick(isAr, "معاينة SRT", "Preview SRT"))
                        }
                        if (showSrtOptions && showSrtPreview && srt.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Text(srt.take(1400), Modifier.fillMaxWidth().height(120.dp).verticalScroll(rememberScrollState()).padding(12.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (showSrtOptions) {
                            OutlinedButton(onClick = { translateSrtSource = 1 }, enabled = srt.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                                Text(pick(isAr, "ترجمة ملف SRT", "Translate SRT"))
                            }
                            Button(onClick = { saveSrt.launch("$baseName.srt") }, enabled = srt.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(8.dp)); Text(pick(isAr, "تأكيد تنزيل ملف SRT", "Confirm SRT download"))
                            }
                        }
                    }
                }
            }
            if (selectedTab == 2) {
                TranscriptionPanel {
                    TranscriptionSectionTitle(Icons.Rounded.History, pick(isAr, "التفريغات المحفوظة", "Saved transcripts"),
                        pick(isAr, "ابحث في تسجيلاتك وافتح نتائجها.", "Find recordings and open their results."))
                    OutlinedTextField(
                        historyQuery, { historyQuery = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        label = { Text(pick(isAr, "ابحث باسم الملف أو في النص", "Search file names or transcripts")) }
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(favoritesOnly, { favoritesOnly = !favoritesOnly },
                            { Text(pick(isAr, "المفضلة", "Favorites")) },
                            leadingIcon = { Icon(Icons.Rounded.Star, null, Modifier.size(18.dp)) })
                        Spacer(Modifier.weight(1f))
                        val options = listOf(pick(isAr, "الأحدث", "Newest"), pick(isAr, "الأقدم", "Oldest"), pick(isAr, "اسم الملف", "File name"))
                        Box {
                            TextButton(onClick = { historySortOpen = true }) {
                                Icon(Icons.Rounded.Sort, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                                Text(options[historySort])
                            }
                            DropdownMenu(expanded = historySortOpen, onDismissRequest = { historySortOpen = false }) {
                                options.forEachIndexed { index, option ->
                                    DropdownMenuItem(text = { Text(option) }, onClick = { historySort = index; historySortOpen = false })
                                }
                            }
                        }
                    }
                    TextButton(onClick = { translateSrtSource = 0 }) {
                        Icon(Icons.Rounded.Subtitles, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                        Text(pick(isAr, "استيراد ملف SRT للترجمة", "Import SRT to translate"))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            historyExportSelectionMode = !historyExportSelectionMode
                            selectedHistoryIds = emptySet()
                        }) { Text(if (historyExportSelectionMode) pick(isAr, "إلغاء التحديد", "Cancel selection") else pick(isAr, "تحديد للتصدير", "Select to export")) }

                    }
                if (historyExportSelectionMode) {
                    val visibleIds = historyItems.map { it.id }.toSet()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            selectedHistoryIds = if (selectedHistoryIds.containsAll(visibleIds)) selectedHistoryIds - visibleIds
                            else selectedHistoryIds + visibleIds
                        }) { Text(pick(isAr, "تبديل تحديد النتائج", "Toggle visible results")) }
                        Button(onClick = { exportTextFiles.launch(null) }, enabled = selectedHistoryIds.isNotEmpty()) {
                            Text(pick(isAr, "حفظ TXT (${selectedHistoryIds.size})", "Export TXT (${selectedHistoryIds.size})"))
                        }
                    }
                }
                }
                if (historyItems.isEmpty()) {
                    TranscriptionEmptyState(Icons.Rounded.History, pick(isAr, "لا توجد تفريغات مطابقة", "No matching transcripts"),
                        pick(isAr, "ستظهر تسجيلاتك المحفوظة هنا.", "Your saved transcripts will appear here."))
                }
                else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 650.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(historyItems, key = { it.id }) { item ->
                        HistoryRow(item, isAr, historyExportSelectionMode, item.id in selectedHistoryIds,
                            onSelect = {
                                if (historyExportSelectionMode) {
                                    selectedHistoryIds = if (item.id in selectedHistoryIds) selectedHistoryIds - item.id else selectedHistoryIds + item.id
                                } else {
                                    onSelectHistory(item.id)
                                    selectedTab = 1
                                }
                            },
                            onDelete = { pendingDelete = item },
                            onFavorite = { onToggleFavorite(item.id) },
                            onChat = { onChatWithTranscript(item.originalName, item.transcript) }
                        )
                    }
                }
            }
            SnackbarHost(snackbar)
        }
    }
    if (isEditing && editorExpanded) {
        ExpandedTextEditor(
            title = pick(isAr, "تحرير النص المفرغ", "Edit transcript"),
            collapseLabel = pick(isAr, "تصغير محرر التفريغ", "Collapse transcript editor"),
            value = editedText,
            onValueChange = { editedText = it },
            onCollapse = { editorExpanded = false; restoreEditorFocus = true },
            fieldTag = "expanded_transcript_editor"
        ) {
            TextButton(onClick = { editorExpanded = false; restoreEditorFocus = true }) { Text(pick(isAr, "رجوع", "Back")) }
            Button(onClick = {
                current?.let { onSaveEditedTranscript(it.id, editedText.text) }
                editorExpanded = false
                isEditing = false
            }, enabled = current != null, modifier = Modifier.testTag("expanded_transcript_save")) {
                Text(pick(isAr, "حفظ النسخة", "Save edited version"))
            }
        }
    }
    translateSrtSource?.let { source ->
        SubtitleTranslationDialog(isAr, srt.takeIf { source == 1 && it.isNotBlank() }, "$baseName.srt") { translateSrtSource = null }
    }
    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(pick(isAr, "حذف التفريغ؟", "Delete transcript?")) },
            text = { Text(item.originalName) },
            confirmButton = { TextButton(onClick = { onDeleteHistory(item.id); pendingDelete = null }) { Text(pick(isAr, "حذف", "Delete")) } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(pick(isAr, "إلغاء", "Cancel")) } }
        )
    }
    if (showTimingReset) AlertDialog(
        onDismissRequest = { showTimingReset = false },
        title = { Text(pick(isAr, "إعادة ضبط توقيت الجمل؟", "Reset caption timing?")) },
        text = { Text(pick(isAr, "سيتم حذف التعديلات اليدوية على التوقيت.", "Manual timing edits will be removed.")) },
        confirmButton = { TextButton(onClick = { onResetCueTimings(); showTimingReset = false }) { Text(pick(isAr, "إعادة الضبط", "Reset")) } },
        dismissButton = { TextButton(onClick = { showTimingReset = false }) { Text(pick(isAr, "إلغاء", "Cancel")) } }
    )
    val correctedDraft = state.pendingCorrectedTranscript
    val correctedSourceId = state.pendingCorrectedTranscriptSourceId
    if (correctedDraft != null && correctedSourceId != null) {
        AlertDialog(
            onDismissRequest = {
                if (!state.isSavingCorrectedTranscript) onDiscardCorrectedAlternative()
            },
            title = { Text(pick(isAr, "نتيجة تصحيح القواعد", "Grammar correction result")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        pick(
                            isAr,
                            "هذه نسخة مؤقتة. لن تُضاف إلى سجل التفريغ إلا إذا اخترت حفظها.",
                            "This is a temporary copy. It will not be added to transcription history unless you choose to save it."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ComparisonColumn(pick(isAr, "الأصلي", "Original"), state.originalForComparison.orEmpty(), Modifier.weight(1f))
                        ComparisonColumn(pick(isAr, "المصحّح", "Corrected"), correctedDraft, Modifier.weight(1f))
                    }
                    state.correctedTranscriptSaveError?.let { error ->
                        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onSaveCorrectedAlternative(correctedSourceId, correctedDraft) },
                    enabled = !state.isSavingCorrectedTranscript
                ) {
                    Text(
                        if (state.isSavingCorrectedTranscript) pick(isAr, "جارٍ الحفظ…", "Saving…")
                        else pick(isAr, "حفظ كنسخة في السجل", "Save copy to history")
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDiscardCorrectedAlternative, enabled = !state.isSavingCorrectedTranscript) {
                    Text(pick(isAr, "تجاهل", "Discard"))
                }
            }
        )
    }
}

@Composable
private fun TranscriptionHeader(isAr: Boolean, working: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BayanIconTile(Icons.Rounded.Mic, null, size = 46.dp,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(pick(isAr, "التفريغ الصوتي", "Audio transcription"),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(if (working) pick(isAr, "جارٍ العمل في الخلفية", "Working in the background")
                else pick(isAr, "صوتك، نص مرتب", "Your audio, in clear text"),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (working) androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun TranscriptionNavigation(isAr: Boolean, selected: Int, onSelect: (Int) -> Unit) {
    val labels = listOf(pick(isAr, "اختيار الملف", "Input"), pick(isAr, "النتيجة", "Result"), pick(isAr, "السجل", "History"))
    val icons = listOf(Icons.Rounded.AudioFile, Icons.Rounded.Description, Icons.Rounded.History)
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().padding(4.dp)) {
            labels.forEachIndexed { index, label ->
                Surface(
                    modifier = Modifier.weight(1f).selectable(selected = selected == index,
                        role = Role.Tab, onClick = { onSelect(index) }),
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected == index) MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent
                ) {
                    Column(Modifier.padding(vertical = 9.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        val color = if (selected == index) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        Icon(icons[index], null, tint = color, modifier = Modifier.size(19.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium,
                            color = if (selected == index) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun TranscriptionPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun TranscriptionSectionTitle(icon: ImageVector, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BayanIconTile(icon, null, size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TranscriptionEmptyState(icon: ImageVector, title: String, message: String) {
    TranscriptionPanel {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BayanIconTile(icon, null, size = 52.dp)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

internal fun filterTranscriptionHistory(
    history: List<TranscriptionHistoryEntity>, query: String, sort: Int, favoritesOnly: Boolean
): List<TranscriptionHistoryEntity> {
    val text = query.trim()
    val selection = history.filter {
        (!favoritesOnly || it.favorite) && (it.originalName.contains(text, true) || it.transcript.contains(text, true))
    }
    return when (sort) {
        1 -> selection.sortedWith(compareBy<TranscriptionHistoryEntity> { it.createdAt }.thenBy { it.id })
        2 -> selection.sortedWith(compareBy<TranscriptionHistoryEntity> { it.originalName.lowercase() }.thenBy { it.id })
        else -> selection.sortedWith(compareByDescending<TranscriptionHistoryEntity> { it.createdAt }.thenByDescending { it.id })
    }
}

@Composable
private fun ComparisonColumn(title: String, text: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            SelectionContainer {
                Text(text, Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()).padding(8.dp),
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private const val GRAMMAR_CORRECTION_PROMPT = """أعد تنسيق النص ليظهر بفقرات منفصلة، مع وضع سطر فارغ بين كل فقرة، وتصحيح جميع الأخطاء الإملائية والنحوية، وإضافة علامات الترقيم المناسبة، واحتفظ بالنص كاملًا دون حذف أو اختصار.

لا تقم بحذف أو اقتصاص أي جزء من النص إطلاقًا.
وإذا وجدت في النص تعدادًا لنقاط فقم بتمييزها، وأيضًا قم بترقيمها وترتيبها."""

@Composable
private fun HistoryRow(
    item: TranscriptionHistoryEntity,
    isAr: Boolean,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onFavorite: () -> Unit,
    onChat: () -> Unit
) {
    var menuOpen by remember(item.id) { mutableStateOf(false) }
    Card(onClick = onSelect, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BayanIconTile(Icons.Rounded.AudioFile, null, size = 40.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.originalName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                val language = item.language.takeIf { it.isNotBlank() } ?: pick(isAr, "لغة غير محددة", "Language undetected")
                Text("$language · ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.createdAt))}",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.transcript.take(100), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = { onSelect() })
            } else {
                IconButton(onClick = onFavorite) {
                    Icon(if (item.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        if (item.favorite) pick(isAr, "إزالة من المفضلة", "Remove favorite") else pick(isAr, "إضافة إلى المفضلة", "Add favorite"),
                        tint = if (item.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, pick(isAr, "خيارات التفريغ", "Transcript options"))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text(pick(isAr, "دردشة مع النص", "Chat with transcript")) },
                            leadingIcon = { Icon(Icons.Rounded.ChatBubbleOutline, null) },
                            onClick = { menuOpen = false; onChat() })
                        DropdownMenuItem(text = { Text(pick(isAr, "حذف", "Delete")) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                            onClick = { menuOpen = false; onDelete() })
                    }
                }
            }
        }
    }
}
