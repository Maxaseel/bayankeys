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

    @Test fun encryptedBackupRestoresCustomLanguageAndSelectedTarget() = runBlocking {
        val original = settings.exportSettingsJson(JSONObject())
        try {
            val legacyLanguages = org.json.JSONArray().put(JSONObject().put("name", "custom_translation_languages")
                .put("type", "string").put("value", """[{"name":"Klingon","code":"tlh"}]"""))
            settings.importSettingsJson(legacyLanguages)
            assertFalse(settings.addCustomTranslationLanguage("Duplicate", "TLH"))
            assertFalse(settings.addCustomTranslationLanguage("Invalid", "bad code"))
            assertFalse(settings.addCustomTranslationLanguage("English", "en"))
            val old = settings.customTranslationLanguagesFlow.first().single { it.code == "tlh" }
            assertEquals("🌐", old.flagEmoji)
            assertEquals("Klingon", old.labelAr)
            val target = requireNotNull(com.example.data.model.TargetTranslateLanguage.custom("Klingon", "tlh", "الكلينغونية", "US"))
            assertTrue(settings.saveCustomTranslationLanguage(target, replaceExisting = true))
            assertEquals("🇺🇸", settings.customTranslationLanguagesFlow.first().single { it.code == "tlh" }.flagEmoji)
            settings.setTargetTranslateLanguage(target)
            val backup = repository.exportBackup("synthetic-backup-password")
            assertFalse(backup.contains("Klingon"))
            settings.importSettingsJson(org.json.JSONArray(), replace = true)
            assertTrue(settings.customTranslationLanguagesFlow.first().isEmpty())
            repository.importBackup(backup, "synthetic-backup-password").getOrThrow()
            val reopened = SettingsRepository(ApplicationProvider.getApplicationContext())
            assertEquals(target, reopened.customTranslationLanguagesFlow.first().single { it.code == "tlh" })
            assertEquals(target, reopened.aiConfigFlow.first().defaultTargetLanguage)
            assertEquals("TLH", target.deepLCode)
        } finally { settings.importSettingsJson(original, replace = true) }
    }

    @Test fun restoresPinnedOrderAndThemeImageWithoutOriginalFile() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val image = File(context.cacheDir, "source-background")
        val contents = byteArrayOf(1, 2, 3, 4)
        image.writeBytes(contents)
        val sourceUri = Uri.fromFile(image).toString()
        settings.updateKeyboardBackground(imageUri = sourceUri)
        val imageOptions = com.example.data.model.KeyboardImageOptions(
            fit = com.example.data.model.KeyboardImageFit.FIT, zoom = 1.75f,
            offsetX = -0.5f, offsetY = 0.25f, opacity = 0.6f
        )
        settings.updateKeyboardImageOptions(imageOptions)
        settings.saveUserKeyboardTheme("Portable", settings.themeConfigFlow.first())
        settings.updateSizeConfig { it.copy(toolbarIconScale = 1.25f) }
        settings.updateToolbarVisibility { it.withQuickToolsVisibility(visible = false) }
        repository.addManualClip("first", true)
        repository.addManualClip("second", true)
        repository.updatePinnedShortcut(db.bayanDao().getPinnedClipboardItems().first { it.text == "first" }.id, "عنو")
        repository.movePinnedClipboardTo(db.bayanDao().getPinnedClipboardItems().last(), 0)
        val expectedOrder = db.bayanDao().getPinnedClipboardItems().map { it.text }
        val backup = repository.exportBackup("portable password")
        assertTrue(image.delete())
        settings.updateSizeConfig { it.copy(toolbarIconScale = 1f) }
        settings.updateKeyboardImageOptions(com.example.data.model.KeyboardImageOptions())
        settings.updateToolbarVisibility { it.withQuickToolsVisibility(visible = true) }
        db.bayanDao().clearPinnedClipboard()

        repository.importBackup(backup, "portable password").getOrThrow()

        assertEquals(expectedOrder, db.bayanDao().getPinnedClipboardItems().map { it.text })
        assertEquals("عنو", db.bayanDao().getPinnedClipboardItems().first { it.text == "first" }.shortcut)
        assertEquals(1.25f, settings.sizeConfigFlow.first().toolbarIconScale, 0.001f)
        assertFalse(settings.toolbarVisibilityFlow.first().showQuickTools)
        val restoredUri = settings.themeConfigFlow.first().backgroundImageUri
        assertNotEquals(sourceUri, restoredUri)
        assertEquals(restoredUri, settings.userKeyboardThemesFlow.first().single().config.backgroundImageUri)
        assertEquals(imageOptions, settings.themeConfigFlow.first().backgroundImageOptions)
        assertEquals(imageOptions, settings.userKeyboardThemesFlow.first().single().config.backgroundImageOptions)
        settings.updateKeyboardImageOptions(com.example.data.model.KeyboardImageOptions())
        settings.applyUserKeyboardTheme(settings.userKeyboardThemesFlow.first().single())
        assertEquals(imageOptions, settings.themeConfigFlow.first().backgroundImageOptions)
        val restored = context.contentResolver.openInputStream(Uri.parse(restoredUri!!))!!.use { it.readBytes() }
        assertArrayEquals(contents, restored)
    }

    @Test fun selectiveRestoreReplacesOnlyPinnedClipboard() = runBlocking {
        repository.addManualClip("from backup", true)
        repository.addCustomWord("old", KeyboardLanguage.ENGLISH)
        settings.updateSizeConfig { it.copy(toolbarIconScale = 1.2f) }
        val backup = repository.exportBackup("backup password")
        db.bayanDao().clearPinnedClipboard()
        repository.addManualClip("current", true)
        repository.addManualClip("recent", false)
        repository.addCustomWord("keep", KeyboardLanguage.ENGLISH)
        settings.updateSizeConfig { it.copy(toolbarIconScale = 0.9f) }
        repository.importBackup(backup, "backup password",
            setOf(com.example.data.model.BackupSection.CLIPBOARD)).getOrThrow()
        assertEquals(listOf("from backup"), db.bayanDao().getPinnedClipboardItems().map { it.text })
        assertNotNull(db.bayanDao().findClipboardByText("recent"))
        assertNotNull(db.bayanDao().getWord("keep", KeyboardLanguage.ENGLISH.code))
        assertEquals(0.9f, settings.sizeConfigFlow.first().toolbarIconScale, 0.001f)
    }

    @Test fun backupCannotExportOrReplaceTheLocalVaultVerifier() = runBlocking {
        val local = "PASSWORD:2:local-test-salt:local-test-digest"
        settings.setVaultLock(true, local)
        val exported = settings.exportSettingsJson(JSONObject())
        assertFalse(exported.toString().contains(local))
        val imported = org.json.JSONArray().put(JSONObject()
            .put("name", "vault_method_v1").put("type", "string").put("value", "BIOMETRIC"))
        settings.importSettingsJson(imported, replace = true)
        assertEquals(local, settings.vaultLockFlow.first().encoded)
        assertTrue(settings.vaultLockFlow.first().enabled)
    }

    @Test fun profilesRestoreKeyboardSettingsButKeepDevicePrivacy() = runBlocking {
        settings.updateSizeConfig { it.copy(toolbarIconScale = 1.2f, showNumberRow = false) }
        settings.saveKeyboardProfile("Work")
        settings.setVaultLock(true, null)
        settings.setClipboardPrivacy(30, "com.example.work")
        settings.updateSizeConfig { it.copy(toolbarIconScale = 0.9f, showNumberRow = true) }
        settings.saveKeyboardProfile("Personal")
        settings.applyKeyboardProfile("Work")
        assertEquals(1.2f, settings.sizeConfigFlow.first().toolbarIconScale, 0.001f)
        assertFalse(settings.sizeConfigFlow.first().showNumberRow)
        assertTrue(settings.vaultLockFlow.first().enabled)
        assertEquals(setOf("com.example.work"), settings.clipboardPrivacyFlow.first().excludedEditors)
        settings.applyKeyboardProfile("Personal")
        assertTrue(settings.sizeConfigFlow.first().showNumberRow)
        settings.deleteKeyboardProfile("Work")
        assertEquals(listOf("Personal"), settings.keyboardProfilesFlow.first())
    }

    @Test fun retentionHidesExpiredRowsAndPreservesPinnedRows() = runBlocking {
        val now = System.currentTimeMillis()
        val dao = db.bayanDao()
        dao.insertClipboardItem(com.example.data.local.ClipboardEntity(text = "expired", timestamp = now - 120_000))
        dao.insertClipboardItem(com.example.data.local.ClipboardEntity(text = "pinned", timestamp = now - 120_000, isPinned = true))
        dao.insertClipboardItem(com.example.data.local.ClipboardEntity(text = "fresh", timestamp = now))
        settings.setClipboardPrivacy(1, "")
        assertEquals(setOf("pinned", "fresh"), repository.clipboardItems.first().map { it.text }.toSet())
        dao.deleteExpiredClipboard(now - 60_000)
        assertNull(dao.findClipboardByText("expired"))
        assertNotNull(dao.findClipboardByText("pinned"))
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

    @Test fun encryptedNotesBackupRestoresAndLegacyBackupKeepsExistingNotes() = runBlocking {
        val dao = db.bayanDao()
        val folder = dao.insertNoteFolder(com.example.data.local.NoteFolderEntity(name = "Study"))
        dao.insertNote(com.example.data.local.NoteEntity(title = "Saved note", content = "Private note text", folderId = folder, isPinned = true))
        val backup = repository.exportBackup("synthetic backup password")
        assertFalse(backup.contains("Private note text"))
        dao.insertNote(com.example.data.local.NoteEntity(title = "Keep when excluded", content = "Other"))
        repository.importBackup(backup, "synthetic backup password", setOf(com.example.data.model.BackupSection.CLIPBOARD)).getOrThrow()
        assertEquals(2, dao.getNotesOnce().size)
        dao.clearNotes()
        dao.clearNoteFolders()
        repository.importBackup(backup, "synthetic backup password", setOf(com.example.data.model.BackupSection.NOTES)).getOrThrow()
        val (folders, notes) = dao.getNotesSnapshot()
        assertEquals("Study", folders.single().name)
        assertEquals("Private note text", notes.single().content)
        assertEquals(folders.single().id, notes.single().folderId)
        assertTrue(notes.single().isPinned)
        val legacy = """{"backupVersion":5,"learnedWords":[],"settings":[]}"""
        repository.importBackup(legacy, "", setOf(com.example.data.model.BackupSection.NOTES)).getOrThrow()
        assertEquals("Saved note", dao.getNotesOnce().single().title)
    }
}
