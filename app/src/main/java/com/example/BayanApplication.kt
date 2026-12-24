package com.example

import android.app.Application
import com.example.data.local.DeepgramApiKeyStore
import com.example.data.local.BayanDatabase
import com.example.data.local.SettingsRepository
import com.example.data.dictionary.ImportedDictionaryStore
import com.example.data.remote.AiTranslationService
import com.example.data.repository.BayanRepository
import com.example.ui.ChatWorkspace
import com.example.ui.TranscriptionViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BayanApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: BayanDatabase by lazy { BayanDatabase.getInstance(this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val importedDictionaryStore: ImportedDictionaryStore by lazy { ImportedDictionaryStore(this) }
    val bayanRepository: BayanRepository by lazy {
        BayanRepository(database.bayanDao(), settingsRepository, DeepgramApiKeyStore(this), importedDictionaryStore)
    }
    val aiTranslationService: AiTranslationService by lazy { AiTranslationService(applicationContext) }
    internal val ocrModels by lazy {
        com.example.ocr.OcrModels(java.io.File(noBackupFilesDir, "ocr"), applicationScope)
    }

    internal val transcriptionCenter by lazy { TranscriptionViewModel(this) }

    internal val chatWorkspace by lazy {
        ChatWorkspace(
            CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            settingsRepository.chatSessionsFlow,
            settingsRepository::saveChatSession,
            settingsRepository::setChatSessionPinned,
            settingsRepository::deleteChatSession,
            { id, token -> ChatGenerationService.start(this, id, token) },
            aiTranslationService::newChatRequest
        )
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            bayanRepository.ensureSeeded()
        }
    }
}
