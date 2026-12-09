package com.example.ui

import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BayanApplication
import com.example.data.local.DeepgramApiKeyStore
import com.example.data.local.TranscriptionHistoryEntity
import com.example.data.local.TranscriptionSettingsStore
import com.example.data.remote.AudioProvider
import com.example.data.remote.DeepgramProvider
import com.example.data.remote.buildTranscriptSrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TranscriptionUiState(
    val hasSavedApiKey: Boolean = false,
    val isSavingApiKey: Boolean = false,
    val isTestingApiKey: Boolean = false,
    val apiKeyTestMessage: String? = null,
    val selectedUri: Uri? = null,
    val selectedFileName: String? = null,
    val selectedFileSizeBytes: Long? = null,
    val selectedDurationMs: Long? = null,
    val isTranscribing: Boolean = false,
    val uploadProgress: Float? = null,
    val currentTranscript: TranscriptionHistoryEntity? = null,
    val history: List<TranscriptionHistoryEntity> = emptyList(),
    val maxWordsPerLine: Int = 7,
    val selectedLanguageCode: String? = null,
    val smartFormatEnabled: Boolean = true,
    val punctuateEnabled: Boolean = true,
    val paragraphsEnabled: Boolean = true,
    val errorMessage: String? = null,
    val currentSrt: String? = null,
    val completedTranscriptId: Long? = null
)

class TranscriptionViewModel(private val app: BayanApplication) : ViewModel() {
    private val dao = app.database.bayanDao()
    private val keyStore = DeepgramApiKeyStore(app.applicationContext)
    private val settingsStore = TranscriptionSettingsStore(app.applicationContext)
    private val provider: AudioProvider = DeepgramProvider(app.contentResolver)
    private val mutableState = MutableStateFlow(TranscriptionUiState())
    val uiState: StateFlow<TranscriptionUiState> = mutableState.asStateFlow()

    init {
        val settings = settingsStore.read()
        mutableState.value = mutableState.value.copy(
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
                mutableState.value = mutableState.value.copy(history = items, currentTranscript = selected ?: mutableState.value.currentTranscript?.takeIf { it.id == 0L })
                refreshSrt()
            }
        }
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

    fun selectFile(uri: Uri, name: String, sizeBytes: Long, durationMs: Long?) {
        mutableState.value = mutableState.value.copy(
            selectedUri = uri,
            selectedFileName = name,
            selectedFileSizeBytes = sizeBytes.takeIf { it >= 0 },
            selectedDurationMs = durationMs?.takeIf { it >= 0 },
            currentTranscript = null,
            currentSrt = null,
            uploadProgress = null,
            errorMessage = null
        )
    }

    fun transcribe() {
        val before = mutableState.value
        val uri = before.selectedUri ?: run {
            mutableState.value = before.copy(errorMessage = "Select an audio or video file first.")
            return
        }
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(
                isTranscribing = true,
                uploadProgress = 0f,
                errorMessage = null,
                completedTranscriptId = null
            )
            try {
                val key = withContext(Dispatchers.IO) { keyStore.read() }
                    ?: throw IllegalStateException("Save a Deepgram API key first.")
                val extension = before.selectedFileName?.substringAfterLast('.', "")?.lowercase().orEmpty()
                val mime = app.contentResolver.getType(uri)
                    ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
                    ?: "application/octet-stream"
                val result = withContext(Dispatchers.IO) {
                    provider.transcribe(
                        uri, mime, before.selectedFileSizeBytes, key,
                        before.selectedLanguageCode, before.smartFormatEnabled,
                        before.punctuateEnabled, before.paragraphsEnabled
                    ) { progress -> mutableState.value = mutableState.value.copy(uploadProgress = progress) }
                }
                val record = TranscriptionHistoryEntity(
                    originalName = before.selectedFileName?.takeIf { it.isNotBlank() } ?: "Transcription",
                    language = result.language,
                    transcript = result.transcript,
                    wordsJson = result.wordsJson
                )
                val id = withContext(Dispatchers.IO) { dao.upsertTranscription(record) }
                val saved = record.copy(id = id)
                mutableState.value = mutableState.value.copy(
                    currentTranscript = saved,
                    currentSrt = buildTranscriptSrt(saved.wordsJson, mutableState.value.maxWordsPerLine, saved.transcript, before.selectedDurationMs),
                    completedTranscriptId = id
                )
            } catch (e: Exception) {
                val savedKey = runCatching { keyStore.read() }.getOrNull()?.takeIf { it.isNotBlank() }
                val safeMessage = e.message?.let { message -> savedKey?.let { message.replace(it, "[redacted]") } ?: message }
                    ?.takeUnless { it.contains("Token ", true) }
                    ?: "Transcription failed. Check your connection and API key."
                mutableState.value = mutableState.value.copy(errorMessage = safeMessage)
            } finally {
                mutableState.value = mutableState.value.copy(isTranscribing = false, uploadProgress = null)
            }
        }
    }

    fun deleteHistory(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteTranscription(id)
            if (mutableState.value.currentTranscript?.id == id) {
                mutableState.value = mutableState.value.copy(currentTranscript = null, currentSrt = null)
            }
        }
    }

    fun selectHistory(id: Long) {
        viewModelScope.launch {
            val item = withContext(Dispatchers.IO) { dao.getTranscriptionById(id) } ?: return@launch
            mutableState.value = mutableState.value.copy(
                selectedUri = null,
                selectedFileName = item.originalName,
                selectedFileSizeBytes = null,
                selectedDurationMs = null,
                currentTranscript = item,
                currentSrt = buildTranscriptSrt(item.wordsJson, mutableState.value.maxWordsPerLine, item.transcript, null),
                errorMessage = null
            )
        }
    }

    fun saveEditedTranscript(id: Long, editedText: String) {
        if (editedText.isBlank()) return
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                dao.getTranscriptionById(id)?.copy(transcript = editedText, createdAt = System.currentTimeMillis())?.also {
                    dao.upsertTranscription(it)
                }
            } ?: return@launch
            mutableState.value = mutableState.value.copy(
                currentTranscript = saved,
                currentSrt = buildTranscriptSrt(saved.wordsJson, mutableState.value.maxWordsPerLine, saved.transcript, mutableState.value.selectedDurationMs),
                errorMessage = null
            )
        }
    }

    fun saveCorrectedAlternative(sourceId: Long, correctedText: String) {
        if (correctedText.isBlank()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val source = dao.getTranscriptionById(sourceId) ?: return@withContext
                dao.upsertTranscription(
                    source.copy(
                        id = 0,
                        originalName = "${source.originalName} — نسخة مصححة",
                        createdAt = System.currentTimeMillis(),
                        transcript = correctedText,
                        wordsJson = "[]"
                    )
                )
            }
        }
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
        val normalized = value.coerceIn(1, 20)
        mutableState.value = mutableState.value.copy(maxWordsPerLine = normalized)
        refreshSrt()
    }

    fun clearMessage() {
        mutableState.value = mutableState.value.copy(errorMessage = null, apiKeyTestMessage = null)
    }

    fun acknowledgeCompletionNotice() {
        mutableState.value = mutableState.value.copy(completedTranscriptId = null)
    }

    private fun refreshSrt() {
        val state = mutableState.value
        mutableState.value = state.copy(currentSrt = state.currentTranscript?.let { buildTranscriptSrt(it.wordsJson, state.maxWordsPerLine, it.transcript, state.selectedDurationMs) })
    }

    class Factory(private val app: BayanApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TranscriptionViewModel::class.java)) return TranscriptionViewModel(app) as T
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
