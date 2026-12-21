package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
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
    onToggleFavorite: (Long) -> Unit,
    onRenameSpeaker: (Int, String) -> Unit,
    onSaveCueTiming: (Int, Long, Long) -> Boolean,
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
    var historyQuery by rememberSaveable { mutableStateOf("") }
    var historySort by rememberSaveable { mutableStateOf(0) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var historyExportSelectionMode by remember { mutableStateOf(false) }
    var selectedHistoryIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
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
        modifier = modifier.fillMaxSize().testTag("transcription_page").verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp), horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.widthIn(max = 760.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BayanIconTile(Icons.Rounded.Mic, null, size = 60.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pick(isAr, "التفريغ الصوتي", "Audio transcription"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(pick(isAr, "حوّل التسجيلات إلى نص واضح، واحفظ التفريغ أو تابع الحوار معه.", "Turn recordings into clear text, save your transcript, or chat with it."), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            TabRow(selectedTabIndex = selectedTab) {
                listOf(pick(isAr, "اختيار الملف", "Input"), pick(isAr, "النتيجة", "Result"), pick(isAr, "السجل", "History")).forEachIndexed { index, label ->
                    Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    })
                }
            }
            if (selectedTab == 0) BayanCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(pick(isAr, "ملف الصوت أو الفيديو", "Audio or video"), style = MaterialTheme.typography.titleLarge)
                    Text(pick(isAr, "استمع أولاً إذا أردت. لا يُرفع الصوت إلى Deepgram إلا بعد بدء التفريغ.",
                        "Preview your audio first. It is uploaded to Deepgram only when you start transcription."),
                        style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = !state.isTranscribing && !recording, onClick = { openAudio.launch(arrayOf("audio/*", "video/*")) }) {
                            Text(pick(isAr, "اختيار ملفات", "Choose files"))
                        }
                    }
                    TextButton(onClick = { translateSrtSource = 0 }) {
                        Text(pick(isAr, "ترجمة ملف SRT", "Translate an SRT file"))
                    }
                    TranscriptionRecorder(isAr, !state.isTranscribing, onRecordingChanged = { recording = it }) {
                        onSelectFiles(listOf(it) + state.selectedFiles)
                    }
                    if (!state.isTranscribing && state.selectedFiles.isNotEmpty()) {
                        Text(pick(isAr, "معاينة قبل الرفع", "Preview before upload"), style = MaterialTheme.typography.titleSmall)
                        TranscriptionPlayback(previewFile, isAr)
                    }
                    if (state.batch.isNotEmpty()) {
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.batch, key = { it.file.uri.toString() }) { item ->
                                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium) {
                                    Column(Modifier.fillMaxWidth().padding(10.dp)) {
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
                                        Text(phase, style = MaterialTheme.typography.labelMedium)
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
                    TextButton(onClick = { showInputOptions = !showInputOptions }) {
                        Text(if (showInputOptions) pick(isAr, "طي الخيارات المتقدمة", "Hide advanced options") else pick(isAr, "الخيارات المتقدمة", "Advanced options"))
                    }
                    if (showInputOptions) Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = state.identifySpeakers, onCheckedChange = onIdentifySpeakers, enabled = !state.isTranscribing)
                        Text(pick(isAr, "فصل المتحدثين (Deepgram)", "Identify speakers (Deepgram)"))
                    }
                    if (!state.hasSavedApiKey) TextButton(onClick = onOpenProviderSettings) {
                        Text(pick(isAr, "إعداد مفتاح Deepgram", "Set up Deepgram"))
                    }
                    if (state.isTranscribing) {
                        OutlinedButton(onClick = onCancelBatch, modifier = Modifier.fillMaxWidth()) {
                            Text(pick(isAr, "إلغاء التفريغ", "Cancel transcription"))
                        }
                    } else {
                        if (state.batch.any { it.phase == TranscriptionPhase.READY }) Button(
                            enabled = state.hasSavedApiKey && !recording, onClick = { startTranscription(false) }, modifier = Modifier.fillMaxWidth()
                        ) { Text(pick(isAr, "ابدأ التفريغ", "Start transcription")) }
                        if (state.batch.any { it.phase == TranscriptionPhase.FAILED || it.phase == TranscriptionPhase.CANCELLED }) OutlinedButton(
                            enabled = state.hasSavedApiKey && !recording, onClick = { startTranscription(true) }, modifier = Modifier.fillMaxWidth()
                        ) { Text(pick(isAr, "أعد محاولة الملفات غير المكتملة", "Retry unfinished files")) }
                    }
                    state.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onClearMessage) { Text(pick(isAr, "إغلاق", "Dismiss")) }
                    }
                }
            }
            if (selectedTab == 1 && transcript.isBlank()) {
                Text(pick(isAr, "ستظهر نتيجة التفريغ هنا.", "Your transcript will appear here."))
            }
            if (selectedTab == 1 && transcript.isNotBlank()) {
                BayanCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(fileName, style = MaterialTheme.typography.titleLarge)
                        TranscriptionPlayback(
                            current?.mediaUri?.let(Uri::parse), isAr, state.cues, state.speakerNames,
                            onTimingEdit = onSaveCueTiming, onRenameSpeaker = onRenameSpeaker
                        )
                        if (current?.wordsJson in listOf("[]", "", "{}")) {
                            Text(pick(isAr, "توقيت الجمل تقديري لعدم توفر توقيت الكلمات.", "Caption timing is estimated because word timing is unavailable."),
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val language = current?.language?.takeIf { it.isNotBlank() } ?: "—"
                            Text(pick(isAr, "اللغة: $language", "Language: $language"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(current?.createdAt ?: System.currentTimeMillis())), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedTextField(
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
                        if (showSrtOptions) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(pick(isAr, "الحد الأقصى لكلمات سطر SRT: ${state.maxWordsPerLine}", "Maximum words per SRT line: ${state.maxWordsPerLine}"), style = MaterialTheme.typography.labelLarge)
                                Slider(value = state.maxWordsPerLine.toFloat().coerceIn(1f, 20f), onValueChange = { onSetMaxWordsPerLine(it.toInt().coerceIn(1, 20)) }, valueRange = 1f..20f, steps = 18, enabled = !state.hasTimingEdits)
                                if (state.hasTimingEdits) TextButton(onClick = { showTimingReset = true }) {
                                    Text(pick(isAr, "إعادة التوقيت الأصلي لتغيير عدد الكلمات", "Reset timing to change the word limit"))
                                }
                            }
                        }
                        if (showSrtOptions && srt.isNotBlank()) {
                            Text(pick(isAr, "معاينة SRT", "SRT preview"), style = MaterialTheme.typography.titleMedium)
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Text(srt.take(1400), Modifier.fillMaxWidth().height(120.dp).verticalScroll(rememberScrollState()).padding(12.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!isEditing) OutlinedButton(onClick = { editedText = TextFieldValue(transcript); isEditing = true }) {
                                Icon(Icons.Rounded.Edit, null); Spacer(Modifier.width(6.dp)); Text(pick(isAr, "تحرير", "Edit"))
                            }
                            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(transcript)); scope.launch { snackbar.showSnackbar(pick(isAr, "تم نسخ النص", "Transcript copied")) } }) { Icon(Icons.Rounded.ContentCopy, null); Spacer(Modifier.width(6.dp)); Text(pick(isAr, "نسخ", "Copy")) }
                            OutlinedButton(onClick = { saveTxt.launch("$baseName.txt") }) { Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(6.dp)); Text("TXT") }
                            OutlinedButton(onClick = { val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, transcript); context.startActivity(Intent.createChooser(intent, pick(isAr, "مشاركة التفريغ", "Share transcript"))) }) { Icon(Icons.Rounded.Share, null); Spacer(Modifier.width(6.dp)); Text(pick(isAr, "مشاركة", "Share")) }
                            OutlinedButton(onClick = { showSrtOptions = true }) { Icon(Icons.Rounded.Subtitles, null); Spacer(Modifier.width(6.dp)); Text(pick(isAr, "تنزيل SRT", "Download SRT")) }
                            Button(onClick = { onChatWithTranscript(current?.originalName ?: fileName, transcript) }) { Icon(Icons.Rounded.ChatBubbleOutline, null); Spacer(Modifier.width(6.dp)); Text(pick(isAr, "دردشة مع النص", "Chat with transcript")) }
                            OutlinedButton(onClick = {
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
                            }) { Text(pick(isAr, "تصحيح القواعد", "Fix grammar")) }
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
                OutlinedTextField(
                    historyQuery, { historyQuery = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(pick(isAr, "ابحث باسم الملف أو في النص", "Search file names or transcripts")) }
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(favoritesOnly, { favoritesOnly = !favoritesOnly }, { Text(pick(isAr, "المفضلة", "Favorites")) })
                    val options = listOf(pick(isAr, "الأحدث", "Newest"), pick(isAr, "الأقدم", "Oldest"), pick(isAr, "اسم الملف", "File name"))
                    FilterChip(true, { historySort = (historySort + 1) % options.size }, { Text(options[historySort]) })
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
                if (historyItems.isEmpty()) Text(pick(isAr, "لا توجد نتائج مطابقة.", "No matching transcripts."))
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
    Card(onClick = onSelect, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.originalName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val language = item.language.takeIf { it.isNotBlank() } ?: pick(isAr, "لغة غير محددة", "Language undetected")
                Text("$language · ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.createdAt))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(item.transcript.take(100), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = { onSelect() })
            } else {
                IconButton(onClick = onFavorite) {
                    Icon(if (item.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        if (item.favorite) pick(isAr, "إزالة من المفضلة", "Remove favorite") else pick(isAr, "إضافة إلى المفضلة", "Add favorite"))
                }
                IconButton(onClick = onChat) { Icon(Icons.Rounded.ChatBubbleOutline, pick(isAr, "دردشة مع النص", "Chat with transcript"), tint = MaterialTheme.colorScheme.primary) }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, pick(isAr, "حذف", "Delete"), tint = MaterialTheme.colorScheme.error) }
            }
        }
    }
}
