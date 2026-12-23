package com.example.ui

import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BayanApplication
import com.example.TranscriptionService
import com.example.data.local.DeepgramApiKeyStore
import com.example.data.local.TranscriptionHistoryEntity
import com.example.data.local.TranscriptionSettingsStore
import com.example.data.remote.AudioProvider
import com.example.data.remote.DeepgramProvider
import com.example.data.remote.TranscriptCue
import com.example.data.remote.editTranscriptCue
import com.example.data.remote.exportTranscriptCues
import com.example.data.remote.reviewTranscriptCues
import com.example.data.remote.updateCueTiming
import java.io.File
import org.json.JSONObject
import org.json.JSONArray
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TranscriptionInputFile(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val durationMs: Long?
)

enum class TranscriptionPhase { READY, QUEUED, UPLOADING, PROCESSING, DONE, FAILED, CANCELLED }

data class TranscriptionFileStatus(
    val file: TranscriptionInputFile,
    val phase: TranscriptionPhase = TranscriptionPhase.READY,
    val progress: Float? = null,
    val error: String? = null,
    val transcriptId: Long? = null
)

internal fun eligibleTranscriptionFiles(statuses: List<TranscriptionFileStatus>, retry: Boolean) =
    statuses.filter {
        if (retry) it.phase == TranscriptionPhase.FAILED || it.phase == TranscriptionPhase.CANCELLED
        else it.phase == TranscriptionPhase.READY
    }

data class TranscriptionUiState(
    val hasSavedApiKey: Boolean = false,
    val isSavingApiKey: Boolean = false,
    val isTestingApiKey: Boolean = false,
    val apiKeyTestMessage: String? = null,
    val selectedFiles: List<TranscriptionInputFile> = emptyList(),
    val isTranscribing: Boolean = false,
    val batch: List<TranscriptionFileStatus> = emptyList(),
    val identifySpeakers: Boolean = false,
    val cues: List<TranscriptCue> = emptyList(),
    val hasTimingEdits: Boolean = false,
    val speakerNames: Map<Int, String> = emptyMap(),
    val originalForComparison: String? = null,
    val completedBatchSequence: Long = 0L,
    val currentTranscript: TranscriptionHistoryEntity? = null,
    val history: List<TranscriptionHistoryEntity> = emptyList(),
    val maxWordsPerLine: Int = 7,
    val selectedLanguageCode: String? = null,
    val smartFormatEnabled: Boolean = true,
    val punctuateEnabled: Boolean = true,
    val paragraphsEnabled: Boolean = true,
    val errorMessage: String? = null,
    val reviewSaveError: Boolean = false,
    val unsavedCueText: String? = null,
    val currentSrt: String? = null,
    val completedTranscriptId: Long? = null,
    val completedTranscriptCount: Int = 0,
    val completedFileCount: Int = 0,
    val pendingCorrectedTranscriptSourceId: Long? = null,
    val pendingCorrectedTranscript: String? = null,
    val isSavingCorrectedTranscript: Boolean = false,
    val correctedTranscriptSaved: Boolean = false,
    val correctedTranscriptSaveError: String? = null
)

class TranscriptionViewModel(private val app: BayanApplication) : ViewModel() {
    private val dao = app.database.bayanDao()
    private val keyStore = DeepgramApiKeyStore(app.applicationContext)
    private val settingsStore = TranscriptionSettingsStore(app.applicationContext)
    private val provider: AudioProvider = DeepgramProvider(app.contentResolver)
    private val recorderPreferences = app.getSharedPreferences("transcription_review", 0)
    private var batchJob: Job? = null
    private var reviewWrite: Job? = null
    private var historySelection = 0L
    private val pendingReviewWrites = mutableMapOf<Long, Int>()
    @Volatile private var activeRun: Any? = null
    private val mutableState = MutableStateFlow(TranscriptionUiState())
    val uiState: StateFlow<TranscriptionUiState> = mutableState.asStateFlow()

    init {
        val settings = settingsStore.read()
        mutableState.value = mutableState.value.copy(
            identifySpeakers = recorderPreferences.getBoolean("identify_speakers", false),
            hasSavedApiKey = runCatching { keyStore.hasKey() }.getOrDefault(false),
            selectedLanguageCode = settings.languageCode,
            smartFormatEnabled = settings.smartFormatEnabled,
            punctuateEnabled = settings.punctuateEnabled,
            paragraphsEnabled = settings.paragraphsEnabled
        )
        viewModelScope.launch {
            dao.observeTranscriptionHistory().collect { items ->
                val currentId = mutableState.value.currentTranscript?.id
                val selected = items.firstOrNull { it.id == currentId }
                val old = mutableState.value
                val current = if (currentId != null && (pendingReviewWrites[currentId] ?: 0) > 0) old.currentTranscript
                    else selected ?: old.currentTranscript
                mutableState.value = old.copy(history = items, currentTranscript = current)
                if (current != old.currentTranscript) refreshSrt()
            }
        }
    }

    fun refreshApiKey() {
        mutableState.value = mutableState.value.copy(hasSavedApiKey = keyStore.hasKey())
    }

    fun saveApiKey(apiKey: String) {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(isSavingApiKey = true, errorMessage = null, apiKeyTestMessage = null)
            val result = withContext(Dispatchers.IO) { runCatching { keyStore.save(apiKey) } }
            mutableState.value = mutableState.value.copy(
                isSavingApiKey = false,
                hasSavedApiKey = result.isSuccess,
                apiKeyTestMessage = if (result.isSuccess) "API key saved securely." else result.exceptionOrNull()?.message,
                errorMessage = null
            )
        }
    }

    /** An empty value tests the already-saved credential without exposing it to UI state. */
    fun testApiKey(apiKey: String) {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(isTestingApiKey = true, apiKeyTestMessage = null, errorMessage = null)
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val supplied = apiKey.trim()
                    val credential = if (supplied.isNotEmpty()) supplied else keyStore.read()
                        ?: throw IllegalStateException("Save a Deepgram API key first.")
                    provider.testApiKey(credential)
                }
            }
            mutableState.value = mutableState.value.copy(
                isTestingApiKey = false,
                apiKeyTestMessage = if (result.isSuccess) "Deepgram API key is valid."
                else result.exceptionOrNull()?.message ?: "Unable to test API key."
            )
        }
    }

    fun deleteApiKey() {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { keyStore.delete() } }
            mutableState.value = mutableState.value.copy(
                hasSavedApiKey = result.isFailure && runCatching { keyStore.hasKey() }.getOrDefault(false),
                apiKeyTestMessage = if (result.isSuccess) "Saved API key deleted." else result.exceptionOrNull()?.message,
                errorMessage = null
            )
        }
    }

    fun selectFiles(files: List<TranscriptionInputFile>) {
        val old = mutableState.value
        if (old.isTranscribing) return
        val chosen = files.distinctBy { it.uri }
        mutableState.value = old.copy(
            selectedFiles = chosen,
            batch = chosen.map { file -> old.batch.firstOrNull { it.file.uri == file.uri }?.copy(file = file) ?: TranscriptionFileStatus(file) },
            errorMessage = null
        )
        old.selectedFiles.filter { prior -> chosen.none { it.uri == prior.uri } }.forEach { forgetRecording(it.uri) }
    }

    fun setIdentifySpeakers(enabled: Boolean) {
        mutableState.update { it.copy(identifySpeakers = enabled) }
        recorderPreferences.edit().putBoolean("identify_speakers", enabled).apply()
    }

    fun transcribe() = startBatch(retry = false)
    fun retryFailed() = startBatch(retry = true)

    private fun startBatch(retry: Boolean) {
        val before = mutableState.value
        if (before.isTranscribing) return
        val targets = eligibleTranscriptionFiles(before.batch, retry)
        if (targets.isEmpty()) return
        val token = Any()
        activeRun = token
        val queued = targets.map { it.file.uri }.toSet()
        mutableState.update { state -> state.copy(
            batch = state.batch.map { if (it.file.uri in queued) it.copy(phase = TranscriptionPhase.QUEUED, error = null, progress = null) else it },
            isTranscribing = true, errorMessage = null, completedTranscriptId = null,
            completedFileCount = targets.size, completedTranscriptCount = 0
        ) }
        TranscriptionService.start(app, before.completedBatchSequence)
        batchJob = viewModelScope.launch(start = CoroutineStart.LAZY) {
            var lastSaved: TranscriptionHistoryEntity? = null
            var count = 0
            try {
                val key = withContext(Dispatchers.IO) { keyStore.read() }
                    ?: error("Save a Deepgram API key first.")
                for (item in targets) {
                    ensureActive()
                    val file = item.file
                    updateFile(file.uri) { it.copy(phase = TranscriptionPhase.UPLOADING) }
                    try {
                        val mime = withContext(Dispatchers.IO) {
                            app.contentResolver.getType(file.uri) ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                                file.name.substringAfterLast('.', "").lowercase()
                            ) ?: "application/octet-stream"
                        }
                        val result = provider.transcribe(
                            file.uri, mime, file.sizeBytes.takeIf { it >= 0 }, key, before.selectedLanguageCode,
                            before.smartFormatEnabled, before.punctuateEnabled, before.paragraphsEnabled, before.identifySpeakers
                        ) { progress ->
                            if (activeRun === token) updateFile(file.uri) {
                                if (it.phase != TranscriptionPhase.UPLOADING && it.phase != TranscriptionPhase.PROCESSING) it
                                else it.copy(
                                    phase = if (progress == 1f) TranscriptionPhase.PROCESSING else TranscriptionPhase.UPLOADING,
                                    progress = progress
                                )
                            }
                        }
                        val record = TranscriptionHistoryEntity(
                            originalName = file.name.ifBlank { "Transcription" },
                            language = result.language, transcript = result.transcript, wordsJson = result.wordsJson,
                            mediaUri = file.uri.toString(), durationMs = file.durationMs
                        )
                        withContext(NonCancellable) {
                            val id = dao.upsertTranscription(record)
                            lastSaved = record.copy(id = id)
                            count++
                            updateFile(file.uri) { it.copy(phase = TranscriptionPhase.DONE, transcriptId = id) }
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        val detail = error.message?.replace(key, "[redacted]")?.takeUnless { it.contains("Token ", true) }
                        updateFile(file.uri) { it.copy(phase = TranscriptionPhase.FAILED, error = detail ?: "Transcription failed.") }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                targets.forEach { item ->
                    updateFile(item.file.uri) {
                        if (it.phase == TranscriptionPhase.QUEUED)
                            it.copy(phase = TranscriptionPhase.FAILED, error = "Check your Deepgram API key and retry.")
                        else it
                    }
                }
            } finally {
                activeRun = null
                val cancelled = mutableState.value.batch.any { it.phase == TranscriptionPhase.CANCELLED }
                lastSaved?.let { showResult(it) }
                mutableState.update { it.copy(
                    isTranscribing = false, completedTranscriptCount = count,
                    completedTranscriptId = lastSaved?.id,
                    completedBatchSequence = it.completedBatchSequence + if (cancelled) 0 else 1
                ) }
                batchJob = null
            }
        }.also { it.start() }
    }

    fun cancelBatch() {
        if (!mutableState.value.isTranscribing) return
        activeRun = null
        mutableState.update { state ->
            state.copy(batch = state.batch.map {
                if (it.phase in setOf(TranscriptionPhase.QUEUED, TranscriptionPhase.UPLOADING, TranscriptionPhase.PROCESSING))
                    it.copy(phase = TranscriptionPhase.CANCELLED)
                else it
            })
        }
        batchJob?.cancel()
    }

    private fun updateFile(uri: Uri, edit: (TranscriptionFileStatus) -> TranscriptionFileStatus) {
        mutableState.update { state -> state.copy(batch = state.batch.map { if (it.file.uri == uri) edit(it) else it }) }
    }

    fun toggleFavorite(id: Long) { viewModelScope.launch { dao.toggleTranscriptionFavorite(id) } }

    fun deleteHistory(id: Long) {
        viewModelScope.launch {
            val row = dao.getTranscriptionById(id)
            dao.deleteTranscription(id)
            if (mutableState.value.currentTranscript?.id == id) {
                mutableState.update { it.copy(currentTranscript = null, currentSrt = null, cues = emptyList()) }
            }
            mutableState.update { state -> state.copy(batch = state.batch.map {
                if (it.transcriptId == id) it.copy(transcriptId = null) else it
            }) }
            row?.mediaUri?.let(Uri::parse)?.let(::forgetRecording)
        }
    }

    private fun forgetRecording(uri: Uri) {
        if (uri.scheme != "file") return
        val file = uri.path?.let(::File) ?: return
        if (file.parentFile != File(app.filesDir, "transcription-recordings")) return
        viewModelScope.launch {
            if (dao.countTranscriptionMediaReferences(uri.toString()) != 0 ||
                mutableState.value.selectedFiles.any { it.uri == uri }) return@launch
            withContext(Dispatchers.IO) { file.delete() }
        }
    }

    fun selectHistory(id: Long) {
        val request = ++historySelection
        if (mutableState.value.currentTranscript?.id == id) return
        viewModelScope.launch {
            while (request == historySelection) {
                val previous = reviewWrite
                previous?.join()
                if (previous !== reviewWrite) continue
                val row = dao.getTranscriptionById(id)
                if (previous !== reviewWrite) continue
                if (request == historySelection && row != null && pendingReviewWrites[id] == null) showResult(row)
                return@launch
            }
        }
    }

    private fun showResult(item: TranscriptionHistoryEntity) {
        val edits = decodeObject(item.cueTimingEdits)
        mutableState.update {
            it.copy(currentTranscript = item, maxWordsPerLine = edits.optInt("limit", 7).coerceIn(1, 20), errorMessage = null)
        }
        refreshSrt()
    }

    fun saveEditedTranscript(id: Long, editedText: String) {
        if (editedText.isBlank()) return
        viewModelScope.launch {
            reviewWrite?.join()
            val saved = withContext(Dispatchers.IO) {
                dao.getTranscriptionById(id)?.copy(transcript = editedText, cueTimingEdits = "{}", createdAt = System.currentTimeMillis())?.also {
                    dao.upsertTranscription(it)
                }
            } ?: return@launch
            if (mutableState.value.currentTranscript?.id == id) showResult(saved)
        }
    }

    /** Holds a corrected reply in transient UI state; this does not create a history record. */
    fun stageCorrectedAlternative(sourceId: Long, correctedText: String) {
        val cleaned = correctedText.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            val source = dao.getTranscriptionById(sourceId) ?: return@launch
            mutableState.value = mutableState.value.copy(
                pendingCorrectedTranscriptSourceId = sourceId,
                pendingCorrectedTranscript = cleaned,
                originalForComparison = source.transcript,
                isSavingCorrectedTranscript = false,
                correctedTranscriptSaved = false,
                correctedTranscriptSaveError = null
            )
        }
    }

    /** Persists the staged corrected copy only after an explicit save action from the user. */
    fun saveCorrectedAlternative(sourceId: Long, correctedText: String) {
        if (correctedText.isBlank() || mutableState.value.isSavingCorrectedTranscript) return
        mutableState.value = mutableState.value.copy(
            isSavingCorrectedTranscript = true,
            correctedTranscriptSaveError = null
        )
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val source = dao.getTranscriptionById(sourceId)
                        ?: error("The original transcript is no longer available.")
                    dao.upsertTranscription(
                        source.copy(
                            id = 0,
                            originalName = "${source.originalName} — نسخة مصححة",
                            createdAt = System.currentTimeMillis(),
                            transcript = correctedText.trim(),
                            wordsJson = "[]",
                            speakerNames = "{}",
                            cueTimingEdits = "{}",
                            favorite = false
                        )
                    )
                }
            }
            mutableState.value = if (result.isSuccess) {
                mutableState.value.copy(
                    pendingCorrectedTranscriptSourceId = null,
                    pendingCorrectedTranscript = null,
                    originalForComparison = null,
                    isSavingCorrectedTranscript = false,
                    correctedTranscriptSaved = true,
                    correctedTranscriptSaveError = null
                )
            } else {
                mutableState.value.copy(
                    isSavingCorrectedTranscript = false,
                    correctedTranscriptSaveError = result.exceptionOrNull()?.message
                        ?: "Could not save the corrected transcript."
                )
            }
        }
    }

    fun discardCorrectedAlternative() {
        if (mutableState.value.isSavingCorrectedTranscript) return
        mutableState.value = mutableState.value.copy(
            pendingCorrectedTranscriptSourceId = null,
            pendingCorrectedTranscript = null,
            originalForComparison = null,
            correctedTranscriptSaveError = null
        )
    }

    fun acknowledgeCorrectedAlternativeSaved() {
        mutableState.value = mutableState.value.copy(correctedTranscriptSaved = false)
    }

    fun setLanguage(languageCode: String?) {
        val value = languageCode?.trim()?.takeIf { it.isNotEmpty() }
        mutableState.value = mutableState.value.copy(selectedLanguageCode = value)
        settingsStore.setLanguage(value)
    }

    fun setSmartFormatEnabled(enabled: Boolean) {
        mutableState.value = mutableState.value.copy(smartFormatEnabled = enabled)
        settingsStore.setSmartFormat(enabled)
    }

    fun setPunctuateEnabled(enabled: Boolean) {
        mutableState.value = mutableState.value.copy(punctuateEnabled = enabled)
        settingsStore.setPunctuate(enabled)
    }

    fun setParagraphsEnabled(enabled: Boolean) {
        mutableState.value = mutableState.value.copy(paragraphsEnabled = enabled)
        settingsStore.setParagraphs(enabled)
    }

    fun setMaxWordsPerLine(value: Int) {
        if (mutableState.value.hasTimingEdits) return
        val limit = value.coerceIn(1, 20)
        mutableState.update { it.copy(maxWordsPerLine = limit) }
        val row = mutableState.value.currentTranscript
        val edits = row?.let { decodeObject(it.cueTimingEdits) }
        if (row != null && edits != null && (edits.has("segments") || edits.has("limit"))) {
            edits.remove("segments")
            edits.put("limit", limit)
            persistReview(row.copy(cueTimingEdits = edits.toString()))
        } else refreshSrt()
    }

    fun saveCueText(index: Int, text: String): Boolean {
        val state = mutableState.value
        val row = state.currentTranscript ?: return false
        val (updatedText, updatedEdits) = editTranscriptCue(
            row.wordsJson, state.maxWordsPerLine, row.transcript, row.durationMs, row.cueTimingEdits, index, text
        ) ?: return false
        val updated = row.copy(transcript = updatedText, cueTimingEdits = updatedEdits)
        mutableState.update { it.copy(currentTranscript = updated) }
        refreshSrt()
        enqueueReviewWrite(row.id, text) { dao.updateTranscriptCue(row.id, updatedText, updatedEdits) }
        return true
    }

    fun saveCueTiming(index: Int, start: Long, end: Long): Boolean {
        val state = mutableState.value
        val row = state.currentTranscript ?: return false
        updateCueTiming(state.cues, index, start, end, row.durationMs) ?: return false
        val root = decodeObject(row.cueTimingEdits)
        val times = root.optJSONObject("times") ?: JSONObject()
        times.put(index.toString(), JSONArray().put(start).put(end))
        root.put("limit", state.maxWordsPerLine).put("times", times)
        persistReview(row.copy(cueTimingEdits = root.toString()))
        return true
    }

    fun resetCueTimings() {
        val row = mutableState.value.currentTranscript ?: return
        val edits = decodeObject(row.cueTimingEdits)
        edits.remove("times")
        persistReview(row.copy(cueTimingEdits = if (edits.has("segments")) edits.toString() else "{}"))
    }

    fun renameSpeaker(speaker: Int, name: String) {
        val row = mutableState.value.currentTranscript ?: return
        val names = decodeObject(row.speakerNames)
        if (name.isBlank()) names.remove(speaker.toString()) else names.put(speaker.toString(), name.trim().take(60))
        persistReview(row.copy(speakerNames = names.toString()))
    }

    private fun persistReview(row: TranscriptionHistoryEntity) {
        mutableState.update { it.copy(currentTranscript = row) }
        refreshSrt()
        enqueueReviewWrite(row.id) { dao.updateTranscriptionReview(row.id, row.speakerNames, row.cueTimingEdits) }
    }

    private fun enqueueReviewWrite(id: Long, failedText: String? = null, save: suspend () -> Unit) {
        pendingReviewWrites[id] = (pendingReviewWrites[id] ?: 0) + 1
        val previous = reviewWrite
        reviewWrite = viewModelScope.launch {
            previous?.join()
            try {
                save()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(reviewSaveError = true, unsavedCueText = failedText ?: it.unsavedCueText) }
            } finally {
                val remaining = (pendingReviewWrites[id] ?: 1) - 1
                if (remaining > 0) pendingReviewWrites[id] = remaining else {
                    pendingReviewWrites.remove(id)
                    val saved = dao.getTranscriptionById(id)
                    if (saved != null && pendingReviewWrites[id] == null && mutableState.value.currentTranscript?.id == id) {
                        mutableState.update { it.copy(currentTranscript = saved) }
                        refreshSrt()
                    }
                }
            }
        }
    }

    fun clearMessage() { mutableState.update { it.copy(errorMessage = null, reviewSaveError = false, unsavedCueText = null) } }

    fun acknowledgeCompletionNotice() { mutableState.update { it.copy(completedTranscriptId = null) } }

    private fun refreshSrt() {
        val state = mutableState.value
        val row = state.currentTranscript
        val edits = row?.let { decodeObject(it.cueTimingEdits).optJSONObject("times") }
        val cues = row?.let {
            reviewTranscriptCues(it.wordsJson, state.maxWordsPerLine, it.transcript, it.durationMs, it.cueTimingEdits)
        }.orEmpty()
        val names = row?.let { decodeObject(it.speakerNames) } ?: JSONObject()
        val speakerNames = names.keys().asSequence().mapNotNull { key ->
            key.toIntOrNull()?.let { it to names.optString(key) }
        }.toMap()
        mutableState.update { it.copy(cues = cues, speakerNames = speakerNames, hasTimingEdits = (edits?.length() ?: 0) > 0,
            currentSrt = exportTranscriptCues(cues).takeIf(String::isNotBlank)) }
    }

    private fun decodeObject(raw: String): JSONObject = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }

}
