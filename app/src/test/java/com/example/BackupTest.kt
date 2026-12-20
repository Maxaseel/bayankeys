package com.example

import android.content.Context
import android.util.Base64
import android.net.Uri
import java.io.File
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BackupApiKeyStore
import com.example.data.local.BayanDatabase
import com.example.data.local.CustomProviderEntity
import com.example.data.local.SettingsRepository
import com.example.data.model.AiProviderType
import com.example.data.model.KeyboardLanguage
import com.example.data.model.TargetTranslateLanguage
import com.example.data.model.TranslationProviderType
import com.example.data.repository.BayanRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupTest {
    private lateinit var db: BayanDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var repository: BayanRepository
    private val keyStore = FakeKeyStore()

    private class FakeKeyStore : BackupApiKeyStore {
        var key: String? = null
        override fun read() = key
        override fun save(apiKey: String) { key = apiKey }
        override fun delete() { key = null }
    }

    @Before fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, BayanDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(context)
        repository = BayanRepository(db.bayanDao(), settings, keyStore)
    }

    @After fun close() { db.close() }

    @Test fun encryptedBackupRestoresAllCredentialStoresAndData() = runBlocking {
        settings.updateAiCredentials(AiProviderType.GEMINI, "keyboard-secret", "model")
        settings.updateChatAiCredentials(AiProviderType.GEMINI, "chat-secret", "model")
        settings.saveYouSearchApiKey("search-secret")
        settings.updateTranslationConfig(TranslationProviderType.DEEPL, "translation-secret", "", TargetTranslateLanguage.ENGLISH)
        db.bayanDao().insertCustomProvider(CustomProviderEntity(id = 42, name = "provider", baseUrl = "https://example.com", apiKey = "custom-secret", selectedModel = "model"))
        keyStore.key = "audio-secret"
        repository.addCustomWord("hello", KeyboardLanguage.ENGLISH)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val icon = File(context.filesDir, "password_icon_library/My icons/original").apply {
            parentFile!!.mkdirs()
            writeBytes(byteArrayOf(9, 8, 7))
        }
        repository.savePasswordEntry(siteName = "example", siteUrl = "", username = "user",
            password = "vault-secret", localIconPath = icon.absolutePath)
        val backup = repository.exportBackup("a backup password")
        for (secret in listOf("keyboard-secret", "chat-secret", "search-secret", "custom-secret", "audio-secret", "translation-secret", "vault-secret", "hello")) assertFalse(backup.contains(secret))
        assertNotEquals(backup, repository.exportBackup("a backup password"))
        settings.updateAiCredentials(AiProviderType.GEMINI, "changed", "model")
        settings.updateChatAiCredentials(AiProviderType.GEMINI, "changed", "model")
        settings.saveYouSearchApiKey("changed")
        settings.updateTranslationConfig(TranslationProviderType.DEEPL, "changed", "", TargetTranslateLanguage.ENGLISH)
        keyStore.key = "changed"
        db.bayanDao().clearCustomProviders()
        db.bayanDao().clearAllLearnedWords()
        db.bayanDao().clearAllPasswordEntries()
        assertTrue(icon.delete())
        assertEquals(1, repository.importBackup(backup, "a backup password").getOrThrow())
        assertEquals("keyboard-secret", settings.aiConfigFlow.first().aiApiKey)
        assertEquals("chat-secret", settings.chatAiConfigFlow.first().aiApiKey)
        assertEquals("search-secret", settings.aiConfigFlow.first().youSearchApiKey)
        assertEquals("translation-secret", settings.aiConfigFlow.first().translationApiKey)
        val entry = repository.passwordEntries.first().single()
        assertEquals("vault-secret", entry.password)
        assertNotEquals(icon.absolutePath, entry.localIconPath)
        assertArrayEquals(byteArrayOf(9, 8, 7), File(entry.localIconPath!!).readBytes())
        assertEquals("audio-secret", keyStore.key)
        assertEquals("custom-secret", db.bayanDao().getCustomProviderById(42)?.apiKey)
        assertEquals("hello", db.bayanDao().getAllLearnedWords().single().word)
    }

    @Test fun restoresPinnedOrderAndThemeImageWithoutOriginalFile() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val image = File(context.cacheDir, "source-background")
        val contents = byteArrayOf(1, 2, 3, 4)
        image.writeBytes(contents)
        val sourceUri = Uri.fromFile(image).toString()
        settings.updateKeyboardBackground(imageUri = sourceUri)
        settings.saveUserKeyboardTheme("Portable", settings.themeConfigFlow.first())
        settings.updateSizeConfig { it.copy(toolbarIconScale = 1.25f) }
        settings.updateToolbarVisibility { it.withQuickToolsVisibility(visible = false) }
        repository.addManualClip("first", true)
        repository.addManualClip("second", true)
        repository.movePinnedClipboardTo(db.bayanDao().getPinnedClipboardItems().last(), 0)
        val expectedOrder = db.bayanDao().getPinnedClipboardItems().map { it.text }
        val backup = repository.exportBackup("portable password")
        assertTrue(image.delete())
        settings.updateSizeConfig { it.copy(toolbarIconScale = 1f) }
        settings.updateToolbarVisibility { it.withQuickToolsVisibility(visible = true) }
        db.bayanDao().clearPinnedClipboard()

        repository.importBackup(backup, "portable password").getOrThrow()

        assertEquals(expectedOrder, db.bayanDao().getPinnedClipboardItems().map { it.text })
        assertEquals(1.25f, settings.sizeConfigFlow.first().toolbarIconScale, 0.001f)
        assertFalse(settings.toolbarVisibilityFlow.first().showQuickTools)
        val restoredUri = settings.themeConfigFlow.first().backgroundImageUri
        assertNotEquals(sourceUri, restoredUri)
        assertEquals(restoredUri, settings.userKeyboardThemesFlow.first().single().config.backgroundImageUri)
        val restored = context.contentResolver.openInputStream(Uri.parse(restoredUri!!))!!.use { it.readBytes() }
        assertArrayEquals(contents, restored)
    }

    @Test fun wrongPasswordAndTamperingDoNotRestoreAnything() = runBlocking {
        repository.addCustomWord("original", KeyboardLanguage.ENGLISH)
        val backup = repository.exportBackup("a backup password")
        repository.addCustomWord("keep", KeyboardLanguage.ENGLISH)
        assertTrue(repository.importBackup(backup, "wrong password").isFailure)
        val envelope = JSONObject(backup)
        val bytes = Base64.decode(envelope.getString("ciphertext"), Base64.NO_WRAP)
        bytes[0] = (bytes[0].toInt() xor 1).toByte()
        envelope.put("ciphertext", Base64.encodeToString(bytes, Base64.NO_WRAP))
        assertTrue(repository.importBackup(envelope.toString(), "a backup password").isFailure)
        assertEquals(2, db.bayanDao().getAllLearnedWords().size)
        assertTrue(repository.importBackup("{}", "").isFailure)
        assertEquals(2, db.bayanDao().getAllLearnedWords().size)
    }

    @Test fun legacyBackupDoesNotDeleteNewCredentialStores() = runBlocking {
        keyStore.key = "audio-secret"
        db.bayanDao().insertCustomProvider(CustomProviderEntity(id = 42, name = "provider", baseUrl = "url", apiKey = "custom-secret", selectedModel = "model"))
        val legacy = """{"backupVersion":5,"learnedWords":[{"word":"hello","languageCode":"en"}],"settings":[]}"""
        assertEquals(1, repository.importBackup(legacy).getOrThrow())
        assertEquals("audio-secret", keyStore.key)
        assertEquals("custom-secret", db.bayanDao().getCustomProviderById(42)?.apiKey)
    }
}
