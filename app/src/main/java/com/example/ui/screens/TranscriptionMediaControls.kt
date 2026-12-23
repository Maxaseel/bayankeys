package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Alignment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.remote.TranscriptCue
import com.example.data.remote.activeTranscriptCue
import com.example.data.remote.formatTranscriptTime
import com.example.data.remote.parseTranscriptTime
import com.example.ui.TranscriptionInputFile
import kotlinx.coroutines.delay
import java.io.File

private fun localized(ar: Boolean, arabic: String, english: String) = if (ar) arabic else english

@Composable
internal fun TranscriptionRecorder(isAr: Boolean, enabled: Boolean, onRecordingChanged: (Boolean) -> Unit, onRecorded: (TranscriptionInputFile) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val recordingChanged by rememberUpdatedState(onRecordingChanged)
    val deliver by rememberUpdatedState(onRecorded)
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var output by remember { mutableStateOf<File?>(null) }
    var startedAt by remember { mutableStateOf(0L) }
    var elapsed by remember { mutableStateOf(0L) }
    var message by remember { mutableStateOf<String?>(null) }

    fun finish(save: Boolean) {
        val active = recorder ?: return
        val file = output
        val duration = SystemClock.elapsedRealtime() - startedAt
        recorder = null
        recordingChanged(false)
        output = null
        val stopped = runCatching { active.stop() }.isSuccess
        runCatching { active.release() }
        if (save && stopped && file != null && file.length() > 0) {
            deliver(TranscriptionInputFile(Uri.fromFile(file), file.name, file.length(), duration))
        } else {
            file?.delete()
            if (save) message = localized(isAr, "تعذر حفظ التسجيل. حاول تسجيل مقطع أطول.", "Could not save the recording. Try a longer clip.")
        }
    }

    fun begin() {
        if (!enabled || recorder != null ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        message = null
        var pendingFile: File? = null
        var pendingRecorder: MediaRecorder? = null
        try {
            val folder = File(context.filesDir, "transcription-recordings").apply { mkdirs() }
            val file = File.createTempFile("recording-", ".m4a", folder).also { pendingFile = it }
            @Suppress("DEPRECATION")
            val active = (if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder())
                .also { pendingRecorder = it }
            active.setAudioSource(MediaRecorder.AudioSource.MIC)
            active.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            active.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            active.setAudioChannels(1)
            active.setOutputFile(file.absolutePath)
            active.setOnErrorListener { _, _, _ ->
                finish(false)
                message = localized(isAr, "توقف التسجيل بسبب خطأ.", "Recording stopped because of an error.")
            }
            active.prepare()
            active.start()
            startedAt = SystemClock.elapsedRealtime()
            elapsed = 0
            output = file
            recorder = active
            recordingChanged(true)
        } catch (_: Exception) {
            runCatching { pendingRecorder?.release() }
            pendingFile?.delete()
            message = localized(isAr, "تعذر بدء التسجيل.", "Could not start recording.")
        }
    }

    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) begin() else message = localized(isAr, "السماح بالميكروفون مطلوب للتسجيل.", "Microphone permission is needed to record.")
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) finish(true) }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            finish(true)
        }
    }
    LaunchedEffect(recorder) {
        while (recorder != null) {
            elapsed = SystemClock.elapsedRealtime() - startedAt
            delay(250)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (recorder == null) {
            Button(modifier = Modifier.fillMaxWidth(), enabled = enabled,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary), onClick = {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) begin()
                else askMic.launch(Manifest.permission.RECORD_AUDIO)
            }) {
                Icon(Icons.Rounded.Mic, null, Modifier.size(19.dp)); Spacer(Modifier.width(8.dp))
                Text(localized(isAr, "تسجيل مباشر", "Record audio"))
            }
        } else {
            Button(onClick = { finish(true) }) { Text(localized(isAr, "إيقاف", "Stop") + " · " + formatTranscriptTime(elapsed).substringBefore(',')) }
            TextButton(onClick = { finish(false) }) { Text(localized(isAr, "تجاهل", "Discard")) }
        }
    }
    message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

@Composable
internal fun TranscriptionPlayback(
    uri: Uri?,
    isAr: Boolean,
    cues: List<TranscriptCue> = emptyList(),
    speakerNames: Map<Int, String> = emptyMap(),
    onTimingEdit: ((Int, Long, Long) -> Boolean)? = null,
    onCueTextEdit: ((Int, String) -> Boolean)? = null,
    onRenameSpeaker: ((Int, String) -> Unit)? = null,
    showTimings: Boolean = true
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var player by remember(uri) { mutableStateOf<MediaPlayer?>(null) }
    var duration by remember(uri) { mutableStateOf(0L) }
    var position by remember(uri) { mutableStateOf(0L) }
    var playing by remember(uri) { mutableStateOf(false) }
    var failed by remember(uri) { mutableStateOf(false) }
    var scrubPosition by remember(uri) { mutableStateOf<Float?>(null) }
    var editingCue by remember(uri) { mutableStateOf<Int?>(null) }
    var editingTextCue by remember(uri) { mutableStateOf<Int?>(null) }
    var editingSpeaker by remember(uri) { mutableStateOf<Int?>(null) }
    DisposableEffect(uri, lifecycle) {
        val media = uri?.let { MediaPlayer() }
        fun failedPlayback() { failed = true; playing = false; player = null }
        if (media != null) {
            runCatching {
                media.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                media.setOnPreparedListener {
                    duration = it.duration.toLong().coerceAtLeast(0)
                    player = it
                }
                media.setOnCompletionListener { playing = false; position = duration }
                media.setOnErrorListener { _, _, _ -> failedPlayback(); true }
                media.setDataSource(context, uri)
                media.prepareAsync()
            }.onFailure { failedPlayback() }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                runCatching { player?.pause() }
                playing = false
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            media?.release()
        }
    }

    fun seek(time: Long) {
        val active = player ?: return
        val target = time.coerceIn(0, duration)
        runCatching {
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= 26) active.seekTo(target, MediaPlayer.SEEK_CLOSEST) else active.seekTo(target.toInt())
            position = target
        }.onFailure { failed = true; playing = false }
    }
    LaunchedEffect(player, playing) {
        val active = player ?: return@LaunchedEffect
        while (playing) {
            position = runCatching { active.currentPosition.toLong() }.getOrDefault(position)
            delay(180)
        }
    }
    if (uri != null) {
        if (failed) {
            Text(localized(isAr, "تعذر فتح الملف الصوتي. تأكد من أنه ما زال متاحاً على هذا الجهاز.", "The audio file is unavailable on this device."))
        } else {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledIconButton(enabled = player != null, onClick = {
                            runCatching {
                                if (playing) player?.pause() else player?.start()
                                playing = !playing
                            }.onFailure { failed = true; playing = false }
                        }) {
                            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                if (playing) localized(isAr, "إيقاف مؤقت", "Pause") else localized(isAr, "تشغيل", "Play"))
                        }
                        Slider(
                            modifier = Modifier.weight(1f),
                            enabled = player != null && duration > 0,
                            value = scrubPosition ?: position.coerceAtMost(duration).toFloat(),
                            onValueChange = { scrubPosition = it },
                            onValueChangeFinished = { scrubPosition?.let { seek(it.toLong()) }; scrubPosition = null },
                            valueRange = 0f..duration.toFloat().coerceAtLeast(1f)
                        )
                    }
                    if (showTimings) Text(formatTranscriptTime(scrubPosition?.toLong() ?: position).substringBefore(',') +
                        " / " + formatTranscriptTime(duration).substringBefore(','),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    fun speakerLabel(id: Int) = speakerNames[id]?.takeIf(String::isNotBlank)
        ?: localized(isAr, "المتحدث ${id + 1}", "Speaker ${id + 1}")

    if (showTimings && cues.isNotEmpty()) {
        val activeIndex = if (player == null) -1 else activeTranscriptCue(cues, position)
        val list = rememberLazyListState()
        LaunchedEffect(activeIndex) {
            if (playing && activeIndex >= 0 && list.layoutInfo.visibleItemsInfo.none { it.index == activeIndex }) {
                list.scrollToItem(activeIndex)
            }
        }
        val caption = cues.getOrNull(activeIndex)
        if (caption != null) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
                Text(caption.text, Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
        LazyColumn(
            state = list, modifier = Modifier.fillMaxWidth().heightIn(max = 315.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(cues) { index, cue ->
                val color = cue.speaker?.let { SPEAKER_COLORS[it % SPEAKER_COLORS.size] }
                Surface(
                    color = if (index == activeIndex) MaterialTheme.colorScheme.primaryContainer
                        else color?.copy(alpha = .14f) ?: MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            cue.speaker?.let { speaker ->
                                TextButton(enabled = onRenameSpeaker != null, onClick = { editingSpeaker = speaker }) {
                                    Text(speakerLabel(speaker))
                                }
                            }
                            if (onTimingEdit != null) TextButton(onClick = { editingCue = index }) {
                                Text(formatTranscriptTime(cue.startMs) + " · " + localized(isAr, "التوقيت", "Timing"))
                            }
                            if (onCueTextEdit != null) IconButton(
                                onClick = { editingTextCue = index }, modifier = Modifier.testTag("edit_caption_$index")
                            ) {
                                Icon(Icons.Rounded.Edit, localized(isAr, "تعديل نص المقطع", "Edit caption text"))
                            }
                        }
                        if (player != null) TextButton(onClick = {
                            seek(cue.startMs)
                        }) { Text(cue.text) }
                        else Text(cue.text, Modifier.padding(bottom = 8.dp))
                    }
                }
            }
        }
    }

    editingTextCue?.let { index ->
        cues.getOrNull(index)?.let { cue ->
            var text by remember(index) { mutableStateOf(cue.text) }
            var invalid by remember(index) { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { editingTextCue = null },
                title = { Text(localized(isAr, "تعديل نص المقطع", "Edit caption text")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(formatTranscriptTime(cue.startMs) + " – " + formatTranscriptTime(cue.endMs))
                        OutlinedTextField(text, { text = it; invalid = false },
                            modifier = Modifier.fillMaxWidth().testTag("caption_text_editor"),
                            label = { Text(localized(isAr, "النص", "Text")) }, isError = invalid)
                        if (invalid) Text(localized(isAr, "أدخل نصًا صالحًا للمقطع.", "Enter valid caption text."),
                            color = MaterialTheme.colorScheme.error)
                    }
                },
                confirmButton = { TextButton(onClick = {
                    if (onCueTextEdit?.invoke(index, text) == true) editingTextCue = null else invalid = true
                }, modifier = Modifier.testTag("save_caption_text")) { Text(localized(isAr, "حفظ", "Save")) } },
                dismissButton = { TextButton(onClick = { editingTextCue = null }) { Text(localized(isAr, "إلغاء", "Cancel")) } }
            )
        }
    }
    editingCue?.let { index ->
        cues.getOrNull(index)?.let { cue ->
            var start by remember(index) { mutableStateOf(formatTranscriptTime(cue.startMs)) }
            var end by remember(index) { mutableStateOf(formatTranscriptTime(cue.endMs)) }
            var invalid by remember(index) { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { editingCue = null },
                title = { Text(localized(isAr, "توقيت الجملة", "Caption timing")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(start, { start = it; invalid = false }, singleLine = true,
                            label = { Text(localized(isAr, "البداية · س:د:ث،مللي", "Start · HH:MM:SS,mmm")) })
                        OutlinedTextField(end, { end = it; invalid = false }, singleLine = true,
                            label = { Text(localized(isAr, "النهاية · س:د:ث،مللي", "End · HH:MM:SS,mmm")) })
                        if (invalid) Text(localized(isAr, "تحقق من الصيغة ومن عدم تداخل الجمل أو تجاوز مدة الصوت.", "Check the format, neighboring captions, and audio duration."), color = MaterialTheme.colorScheme.error)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val from = parseTranscriptTime(start)
                        val to = parseTranscriptTime(end)
                        if (from != null && to != null && onTimingEdit?.invoke(index, from, to) == true) editingCue = null
                        else invalid = true
                    }) { Text(localized(isAr, "حفظ", "Save")) }
                },
                dismissButton = { TextButton(onClick = { editingCue = null }) { Text(localized(isAr, "إلغاء", "Cancel")) } }
            )
        }
    }
    editingSpeaker?.let { id ->
        var name by remember(id) { mutableStateOf(speakerNames[id].orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingSpeaker = null },
            title = { Text(speakerLabel(id)) },
            text = {
                OutlinedTextField(name, { name = it.take(60) }, singleLine = true,
                    label = { Text(localized(isAr, "اسم المتحدث", "Speaker name")) })
            },
            confirmButton = { TextButton(onClick = { onRenameSpeaker?.invoke(id, name); editingSpeaker = null }) { Text(localized(isAr, "حفظ", "Save")) } },
            dismissButton = { TextButton(onClick = { editingSpeaker = null }) { Text(localized(isAr, "إلغاء", "Cancel")) } }
        )
    }
}

private val SPEAKER_COLORS = listOf(Color(0xFF57B5D9), Color(0xFFF0AC58), Color(0xFFBD83DA), Color(0xFF6CB896))
