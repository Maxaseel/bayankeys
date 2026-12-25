package com.example.data.repository

import com.example.data.local.BackupApiKeyStore
import com.example.util.BackupCrypto
import com.example.data.local.BayanDao
import com.example.data.local.ClipboardEntity
import com.example.data.local.PinnedClipboardPlacement
import com.example.data.local.CustomBotEntity
import com.example.data.local.BotGroupEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.LearnedWordEntity
import com.example.data.local.PasswordEntryEntity
import com.example.data.local.SettingsRepository
import com.example.data.local.WordBigramEntity
import com.example.data.local.NoteEntity
import com.example.data.local.NoteFolderEntity
import com.example.data.dictionary.ImportedDictionaryStore
import android.net.Uri
import com.example.data.model.BackupSection
import com.example.data.model.BotIconOption
import com.example.data.model.BotKnowledgeSource
import com.example.data.model.CustomBotItem
import com.example.data.model.BotGroupItem
import com.example.data.model.KeyboardLanguage
import com.example.data.model.PasswordEntryItem
import com.example.data.model.PasswordServiceBrand
import com.example.util.VaultCryptoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.min

data class SuggestionCandidate(
    val text: String,
    val isSpellCorrection: Boolean = false,
    val targetLanguageSwitch: KeyboardLanguage? = null,
    val replacesComposing: Boolean = true,
    val isLearned: Boolean = false
)

class BayanRepository(
    private val dao: BayanDao,
    private val settings: SettingsRepository,
    private val deepgramKeys: BackupApiKeyStore? = null,
    private val importedDictionaries: ImportedDictionaryStore? = null
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    val clipboardItems: Flow<List<ClipboardEntity>> = combine(dao.observeClipboardItems(), settings.clipboardPrivacyFlow) { rows, privacy ->
        rows to privacy.retentionMinutes * 60_000L
    }.transformLatest { (rows, ttl) ->
        if (ttl <= 0L) {
            emit(rows)
        } else {
            val now = System.currentTimeMillis()
            val visible = rows.filter { it.isPinned || it.timestamp > now - ttl }
            emit(visible)
            if (visible.size != rows.size) {
                dao.deleteExpiredClipboard(now - ttl)
            } else {
                val next = visible.filterNot { it.isPinned }.minOfOrNull { it.timestamp }
                if (next != null) {
                    delay((next + ttl - now).coerceAtLeast(1L))
                    dao.deleteExpiredClipboard(System.currentTimeMillis() - ttl)
                }
            }
        }
    }
    val learnedWords: Flow<List<LearnedWordEntity>> = dao.observeLearnedWords()
    val learnedWordsCount: Flow<Int> = dao.observeLearnedWordsCount()
    val dictionaries get() = importedDictionaries?.dictionaries

    suspend fun importDictionary(uri: Uri, layout: KeyboardLanguage) =
        requireNotNull(importedDictionaries).import(uri, layout, ::normalizeForMatch)

    suspend fun deleteDictionary(id: String) { importedDictionaries?.delete(id) }
    val customProviders: Flow<List<CustomProviderEntity>> = dao.observeCustomProviders()
    val customBots: Flow<List<CustomBotItem>> = dao.observeCustomBots().map { rows ->
        rows.map { entity ->
            CustomBotItem(
                id = entity.id,
                name = entity.name,
                prompt = entity.prompt,
                iconOption = BotIconOption.fromId(entity.iconId),
                accentArgb = entity.accentArgb,
                knowledgeSources = BotKnowledgeSource.listFromJson(entity.knowledgeSourcesJson),
                isPinnedToToolbar = entity.isPinnedToToolbar,
                groupId = entity.groupId,
                updatedAt = entity.updatedAt,
                isVisible = entity.isVisible,
                sortOrder = entity.sortOrder
            )
        }
    }
    val botGroups: Flow<List<BotGroupItem>> = dao.observeBotGroups().map { rows ->
        rows.map { BotGroupItem(it.id, it.name, it.accentArgb, it.updatedAt, it.isVisible) }
    }

    val passwordEntries: Flow<List<PasswordEntryItem>> = dao.observePasswordEntries().map { rows ->
        rows.map { entity ->
            PasswordEntryItem(
                id = entity.id,
                siteName = entity.siteName,
                siteUrl = entity.siteUrl,
                username = entity.username,
                password = VaultCryptoHelper.decrypt(entity.encryptedPassword),
                brand = PasswordServiceBrand.fromId(entity.brandId),
                localIconPath = entity.localIconPath,
                notes = entity.notes,
                updatedAt = entity.updatedAt
            )
        }
    }

    /**
     * A fresh installation intentionally starts with no learned words and no pinned clips.
     * User-created data is still populated normally through the regular insert methods.
     */
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        settings.markDictionarySeeded()
    }

    // --- Clipboard ---
    suspend fun captureClipboardText(rawText: String) = withContext(Dispatchers.IO) {
        val text = rawText.trim()
        if (text.isBlank()) return@withContext
        dao.captureClipboardText(text)
    }

    suspend fun addManualClip(text: String, pinned: Boolean) = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return@withContext
        val existing = dao.findClipboardByText(trimmed)
        if (existing != null) {
            dao.updateClipboardPinned(existing.id, pinned || existing.isPinned)
        } else {
            dao.insertClipboardItem(ClipboardEntity(text = trimmed, isPinned = pinned, pinOrder = if (pinned) System.currentTimeMillis() else 0L))
        }
    }

    suspend fun togglePinClipboard(item: ClipboardEntity) = withContext(Dispatchers.IO) {
        val nextOrder = if (!item.isPinned) System.currentTimeMillis() else 0L
        dao.updateClipboardPinned(item.id, !item.isPinned, nextOrder)
    }

    suspend fun updatePinnedShortcut(id: Long, shortcut: String) = withContext(Dispatchers.IO) {
        dao.updatePinnedShortcut(id, shortcut)
    }

    suspend fun movePinnedClipboard(item: ClipboardEntity, direction: Int) = withContext(Dispatchers.IO) {
        if (!item.isPinned) return@withContext
        val pinned = dao.getClipboardItemsOnce(200).filter { it.isPinned }
        val index = pinned.indexOfFirst { it.id == item.id }
        val target = index + direction
        if (index < 0 || target !in pinned.indices) return@withContext
        val other = pinned[target]
        val currentOrder = item.pinOrder
        dao.updateClipboardPinOrder(item.id, other.pinOrder)
        dao.updateClipboardPinOrder(other.id, currentOrder)
    }

    suspend fun movePinnedClipboardTo(item: ClipboardEntity, targetIndex: Int) = withContext(Dispatchers.IO) {
        if (!item.isPinned) return@withContext
        val pinned = dao.getClipboardItemsOnce(200).filter { it.isPinned }.toMutableList()
        val currentIndex = pinned.indexOfFirst { it.id == item.id }
        if (currentIndex < 0 || pinned.isEmpty()) return@withContext
        val safeTarget = targetIndex.coerceIn(0, pinned.lastIndex)
        if (safeTarget == currentIndex) return@withContext
        val moving = pinned.removeAt(currentIndex)
        pinned.add(safeTarget, moving)
        pinned.forEachIndexed { index, clip ->
            dao.updateClipboardPinOrder(clip.id, index.toLong() + 1L)
        }
    }

    suspend fun savePinnedClipboardPlacements(placements: List<PinnedClipboardPlacement>) = withContext(Dispatchers.IO) {
        if (placements.isNotEmpty()) dao.savePinnedClipboardPlacements(placements)
    }

    suspend fun deleteClipboard(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteClipboardItem(id)
    }

    suspend fun clearUnpinnedClipboard() = withContext(Dispatchers.IO) {
        dao.clearUnpinnedClipboard()
    }


    suspend fun exportBackup(password: String): String = withContext(Dispatchers.IO) {
        val (noteFolders, notes) = dao.getNotesSnapshot()
        val words = dao.getAllLearnedWords()
        val wordsJson = JSONArray().apply {
            words.forEach { word ->
                put(JSONObject().apply {
                    put("word", word.word)
                    put("languageCode", word.languageCode)
                    put("frequency", word.frequency)
                    put("lastUsedAt", word.lastUsedAt)
                    put("isUserAdded", word.isUserAdded)
                })
            }
        }
        val bigramsJson = JSONArray().apply {
            dao.getAllBigrams().forEach { link ->
                put(JSONObject().apply {
                    put("prevWord", link.prevWord)
                    put("nextWord", link.nextWord)
                    put("languageCode", link.languageCode)
                    put("frequency", link.frequency)
                    put("lastUsedAt", link.lastUsedAt)
                })
            }
        }
        val pinnedClipboardJson = JSONArray().apply {
            dao.getPinnedClipboardItems().forEachIndexed { index, clip ->
                put(JSONObject().apply {
                    put("text", clip.text)
                    put("timestamp", clip.timestamp)
                    // The array order is the canonical user-visible order.
                    put("pinOrder", index.toLong())
                    put("pinXdp", clip.pinXdp)
                    put("pinYdp", clip.pinYdp)
                    put("pinWidthDp", clip.pinWidthDp)
                    put("shortcut", clip.shortcut)
                })
            }
        }
        val entries = dao.getAllPasswordEntries()
        val passwordsJson = JSONArray().apply {
            entries.forEach { entry ->
                put(JSONObject().apply {
                    put("siteName", entry.siteName)
                    put("siteUrl", entry.siteUrl)
                    put("username", entry.username)
                    put("password", VaultCryptoHelper.decrypt(entry.encryptedPassword))
                    put("brandId", entry.brandId)
                    put("localIconPath", entry.localIconPath ?: JSONObject.NULL)
                    put("notes", entry.notes)
                    put("updatedAt", entry.updatedAt)
                })
            }
        }
        val providersJson = JSONArray().apply {
            dao.observeCustomProviders().first().forEach { provider ->
                put(JSONObject().put("id", provider.id).put("name", provider.name)
                    .put("baseUrl", provider.baseUrl).put("apiKey", provider.apiKey)
                    .put("selectedModel", provider.selectedModel).put("fetchedModelsCsv", provider.fetchedModelsCsv)
                    .put("updatedAt", provider.updatedAt))
            }
        }
        val payload = JSONObject().apply {
            put("backupVersion", 7)
            put("createdAt", System.currentTimeMillis())
            put("learnedWords", wordsJson)
            put("wordBigrams", bigramsJson)
            importedDictionaries?.let { put("importedDictionaries", it.exportBackup()) }
            put("pinnedClipboard", pinnedClipboardJson)
            put("passwords", passwordsJson)
            put("passwordIcons", settings.exportPasswordIcons(entries.mapNotNull { it.localIconPath }))
            put("customProviders", providersJson)
            put("noteFolders", JSONArray().apply {
                noteFolders.forEach { put(JSONObject().put("id", it.id).put("name", it.name)) }
            })
            put("notes", JSONArray().apply {
                notes.forEach { note ->
                    put(JSONObject().put("id", note.id).put("title", note.title).put("content", note.content)
                        .put("folderId", note.folderId ?: JSONObject.NULL).put("isPinned", note.isPinned)
                        .put("updatedAt", note.updatedAt))
                }
            })
            put("deepgramApiKey", deepgramKeys?.read() ?: JSONObject.NULL)
            val themeImages = JSONObject()
            put("settings", settings.exportSettingsJson(themeImages))
            put("themeImages", themeImages)
            put("importedFonts", settings.exportImportedFonts())
        }.toString()
        BackupCrypto.encrypt(payload, password)
    }

    suspend fun importBackup(rawJson: String, password: String = "",
        sections: Set<BackupSection> = BackupSection.entries.toSet()): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(sections.isNotEmpty())
            val restoreSettings = BackupSection.SETTINGS in sections
            val restoreThemes = BackupSection.THEMES in sections
            val restorePasswords = BackupSection.PASSWORDS in sections
            val restoreDictionary = BackupSection.DICTIONARY in sections
            val envelope = JSONObject(rawJson)
            val encrypted = envelope.has("format")
            val root = if (encrypted) JSONObject(BackupCrypto.decrypt(rawJson, password)) else envelope
            require(root.has("backupVersion") && root.optJSONArray("learnedWords") != null) { "Invalid backup" }
            val restoreNotes = encrypted && BackupSection.NOTES in sections && (root.has("notes") || root.has("noteFolders"))
            val noteFolders = if (restoreNotes) root.getJSONArray("noteFolders").let { items ->
                (0 until items.length()).map { i -> items.getJSONObject(i).let { item ->
                    NoteFolderEntity(id = item.getLong("id"), name = item.getString("name"))
                } }.also { folders ->
                    require(folders.all { it.id > 0 && it.name.isNotBlank() })
                    require(folders.map { it.id }.distinct().size == folders.size)
                    require(folders.map { it.name }.distinct().size == folders.size)
                }
            } else null
            val notes = if (restoreNotes) root.getJSONArray("notes").let { items ->
                val folderIds = noteFolders.orEmpty().map { it.id }.toSet()
                (0 until items.length()).map { i -> items.getJSONObject(i).let { item ->
                    NoteEntity(id = item.getLong("id"), title = item.getString("title"), content = item.getString("content"),
                        folderId = if (item.isNull("folderId")) null else item.getLong("folderId"),
                        isPinned = item.getBoolean("isPinned"), updatedAt = item.getLong("updatedAt"))
                } }.also { restoredNotes ->
                    require(restoredNotes.all { it.id > 0 && it.title.isNotBlank() && (it.folderId == null || it.folderId in folderIds) })
                    require(restoredNotes.map { it.id }.distinct().size == restoredNotes.size)
                }
            } else null
            if (encrypted && restoreDictionary && root.has("importedDictionaries") && importedDictionaries != null) {
                importedDictionaries.restoreBackup(root.getJSONArray("importedDictionaries"), ::normalizeForMatch)
            }
            val wordsJson = root.optJSONArray("learnedWords") ?: JSONArray()
            val restored = buildList {
                for (index in 0 until wordsJson.length()) {
                    val item = wordsJson.optJSONObject(index) ?: continue
                    val word = item.optString("word").trim()
                    val language = item.optString("languageCode").trim()
                    if (word.isNotBlank() && language.isNotBlank()) {
                        add(LearnedWordEntity(word, language, item.optInt("frequency", 1), item.optLong("lastUsedAt", System.currentTimeMillis()), item.optBoolean("isUserAdded", false)))
                    }
                }
            }
            val bigramsJson = root.optJSONArray("wordBigrams") ?: JSONArray()
            val restoredBigrams = buildList {
                for (index in 0 until bigramsJson.length()) {
                    val item = bigramsJson.optJSONObject(index) ?: continue
                    val prevWord = item.optString("prevWord").trim()
                    val nextWord = item.optString("nextWord").trim()
                    val language = item.optString("languageCode").trim()
                    if (prevWord.isNotBlank() && nextWord.isNotBlank() && language.isNotBlank()) {
                        add(WordBigramEntity(prevWord, nextWord, language, item.optInt("frequency", 1), item.optLong("lastUsedAt", System.currentTimeMillis())))
                    }
                }
            }
            val settingsJson = root.optJSONArray("settings")
                ?: root.optJSONArray("keyboardSettings")
                ?: JSONArray()

            val pinnedJson = root.optJSONArray("pinnedClipboard") ?: JSONArray()
            val pinned = buildList {
                for (index in 0 until pinnedJson.length()) {
                    val item = pinnedJson.optJSONObject(index) ?: continue
                    val text = item.optString("text").trim()
                    if (text.isNotBlank()) {
                        // Do not trust stored pinOrder values: older backups could contain
                        // values written in the opposite direction. JSON order is canonical.
                        add(
                            ClipboardEntity(
                                text = text,
                                timestamp = item.optLong("timestamp", System.currentTimeMillis()),
                                isPinned = true,
                                pinOrder = index.toLong(),
                                pinXdp = item.optDouble("pinXdp", -1.0).toFloat(),
                                pinYdp = item.optDouble("pinYdp", -1.0).toFloat(),
                                pinWidthDp = item.optDouble("pinWidthDp", 0.0).toFloat(),
                                shortcut = item.optString("shortcut", "")
                            )
                        )
                    }
                }
            }
            val portableIcons = if (encrypted && restorePasswords) root.optJSONObject("passwordIcons") else null
            val restoredIcons = portableIcons?.let(settings::restorePasswordIcons)
            val passwordsJson = (if (restorePasswords) root.optJSONArray("passwords") else null) ?: JSONArray()
            val passwords = buildList {
                for (index in 0 until passwordsJson.length()) {
                    val item = passwordsJson.optJSONObject(index) ?: continue
                    val siteName = item.optString("siteName").trim()
                    val username = item.optString("username")
                    if (siteName.isNotBlank()) add(PasswordEntryEntity(siteName = siteName, siteUrl = item.optString("siteUrl"), username = username, encryptedPassword = VaultCryptoHelper.encrypt(item.optString("password")), brandId = item.optString("brandId", "custom"), localIconPath = item.optString("localIconPath").let { path ->
                        if (restoredIcons != null) restoredIcons[path]
                        else settings.existingPasswordIcon(path)?.absolutePath
                    }, notes = item.optString("notes"), updatedAt = item.optLong("updatedAt", System.currentTimeMillis())))
                }
            }
            val themeImages = if (encrypted && restoreThemes && root.getInt("backupVersion") == 7) root.getJSONObject("themeImages") else null
            val providers = if (encrypted && restoreSettings && root.has("customProviders")) {
                val items = root.getJSONArray("customProviders")
                (0 until items.length()).map { index ->
                    val item = items.getJSONObject(index)
                    CustomProviderEntity(id = item.getLong("id"), name = item.getString("name"),
                        baseUrl = item.getString("baseUrl"), apiKey = item.getString("apiKey"),
                        selectedModel = item.getString("selectedModel"), fetchedModelsCsv = item.optString("fetchedModelsCsv"),
                        updatedAt = item.optLong("updatedAt", System.currentTimeMillis()))
                }
            } else null
            // Older backups omit this field and leave the existing key untouched.
            if (encrypted && restoreSettings && root.has("deepgramApiKey") && deepgramKeys != null) {
                if (root.isNull("deepgramApiKey")) deepgramKeys.delete()
                else deepgramKeys.save(root.getString("deepgramApiKey"))
            }
            if (restoreThemes || restoreSettings) settings.importSettingsJson(
                settingsJson, themeImages, restoreThemes, restoreSettings,
                replace = encrypted && root.optInt("backupVersion") == 7,
                fontData = if (encrypted && restoreThemes) root.optJSONArray("importedFonts") else null
            )
            dao.restoreBackupRows(
                restored.takeIf { restoreDictionary }, restoredBigrams.takeIf { restoreDictionary },
                pinned.takeIf { BackupSection.CLIPBOARD in sections }, passwords.takeIf { restorePasswords }, providers,
                noteFolders, notes
            )
            if (restoreDictionary) restored.size else 0
        }
    }

    // --- Continuous Learning ---
    suspend fun learnCommittedWord(
        rawWord: String,
        previousWord: String?,
        activeLanguage: KeyboardLanguage,
        enabledLanguages: List<KeyboardLanguage>,
        previousPreviousWord: String? = null
    ) = withContext(Dispatchers.IO) {
        val cleaned = cleanLearningToken(rawWord)
        if (cleaned.isEmpty() || (cleaned.length < 2 && !cleaned.all(Char::isDigit))) return@withContext
        val detectedLang = detectLanguageOfWord(cleaned, activeLanguage, enabledLanguages)
        val normalized = if (detectedLang == KeyboardLanguage.ARABIC) cleaned else cleaned.lowercase()
        val existing = dao.getWord(normalized, detectedLang.code)
        val now = System.currentTimeMillis()
        dao.insertWord(
            LearnedWordEntity(
                word = normalized,
                languageCode = detectedLang.code,
                frequency = (existing?.frequency ?: 0) + 2,
                lastUsedAt = now,
                isUserAdded = existing?.isUserAdded ?: false
            )
        )
        val prevCleaned = previousWord?.let(::cleanLearningToken)
        if (!prevCleaned.isNullOrBlank() && (prevCleaned.length >= 2 || prevCleaned.all(Char::isDigit))) {
            val prevNorm = normalizeForMatch(prevCleaned, detectedLang)
            upsertSequenceLink(prevNorm, normalized, detectedLang.code, now)
            val prevPrevCleaned = previousPreviousWord?.let(::cleanLearningToken)
            if (!prevPrevCleaned.isNullOrBlank() && (prevPrevCleaned.length >= 2 || prevPrevCleaned.all(Char::isDigit))) {
                val context = sequenceContextKey(normalizeForMatch(prevPrevCleaned, detectedLang), prevNorm)
                upsertSequenceLink(context, normalized, detectedLang.code, now)
            }
        }
    }

    private suspend fun upsertSequenceLink(context: String, nextWord: String, languageCode: String, now: Long) {
        val existing = dao.getBigram(context, nextWord, languageCode)
        dao.insertBigram(
            WordBigramEntity(
                prevWord = context,
                nextWord = nextWord,
                languageCode = languageCode,
                frequency = (existing?.frequency ?: 0) + 1,
                lastUsedAt = now
            )
        )
    }

    private fun sequenceContextKey(previousPrevious: String, previous: String): String =
        "$previousPrevious\u001f$previous"

    private data class SequencePrediction(
        val nextWord: String,
        val frequency: Int,
        val lastUsedAt: Long,
        val directContext: Boolean,
    )

    private suspend fun getSequencePredictions(
        previousWord: String,
        previousPreviousWord: String?,
        language: KeyboardLanguage,
    ): List<SequencePrediction> {
        val directContext = previousPreviousWord?.takeIf(String::isNotBlank)?.let {
            sequenceContextKey(it, previousWord)
        }
        val rows = (directContext?.let { dao.getNextWordPredictions(it, language.code, 16) }.orEmpty() +
            dao.getNextWordPredictions(previousWord, language.code, 16))
        return rows
            .groupBy { normalizeForMatch(it.nextWord, language) }
            .values
            .map { matches ->
                val representative = matches.maxWithOrNull(compareBy<WordBigramEntity> { it.frequency }.thenBy { it.lastUsedAt })!!
                SequencePrediction(
                    nextWord = representative.nextWord,
                    frequency = matches.sumOf { it.frequency },
                    lastUsedAt = matches.maxOf { it.lastUsedAt },
                    directContext = language == KeyboardLanguage.ARABIC && matches.any { it.prevWord == directContext },
                )
            }
            .sortedWith(compareByDescending<SequencePrediction> { it.directContext }
                .thenByDescending { it.frequency }.thenByDescending { it.lastUsedAt })
    }

    private fun cleanLearningToken(raw: String): String =
        raw.trim().trim { !it.isLetterOrDigit() }

    private fun normalizeForMatch(raw: String, language: KeyboardLanguage): String {
        if (language != KeyboardLanguage.ARABIC && raw.none { it in '\u0600'..'\u06FF' }) return raw.lowercase()
        return buildString {
            raw.lowercase().forEach { ch ->
                when (ch) {
                    in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit // Arabic marks and tatweel
                    'أ', 'إ', 'آ', 'ٱ' -> append('ا')
                    'ى' -> append('ي')
                    'ة' -> append('ه')
                    'ؤ' -> append('و')
                    'ئ' -> append('ي')
                    'ء' -> Unit
                    in '\u0660'..'\u0669' -> append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                    in '\u06F0'..'\u06F9' -> append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                    else -> append(ch)
                }
            }
        }
    }

    suspend fun addCustomWord(word: String, language: KeyboardLanguage) = withContext(Dispatchers.IO) {
        val cleaned = word.trim()
        if (cleaned.isBlank()) return@withContext
        dao.insertWord(
            LearnedWordEntity(
                word = cleaned,
                languageCode = language.code,
                frequency = 500,
                lastUsedAt = System.currentTimeMillis(),
                isUserAdded = true
            )
        )
    }

    suspend fun deleteLearnedWord(word: String, languageCode: String) = withContext(Dispatchers.IO) {
        dao.deleteLearnedWord(word, languageCode)
        val language = KeyboardLanguage.fromCode(languageCode)
        val normalized = normalizeForMatch(word, language)
        dao.getAllBigrams(languageCode).forEach { link ->
            val contextWords = link.prevWord.split('\u001f')
            val referencesWord = contextWords.any { normalizeForMatch(it, language) == normalized } ||
                normalizeForMatch(link.nextWord, language) == normalized
            if (referencesWord) dao.deleteBigram(link.prevWord, link.nextWord, languageCode)
        }
    }

    suspend fun resetLearnedDictionary() = withContext(Dispatchers.IO) {
        dao.clearAllLearnedWords()
        dao.clearAllBigrams()
    }

    // --- Saved Custom AI Providers ---
    suspend fun saveCustomProvider(
        id: Long = 0,
        name: String,
        baseUrl: String,
        apiKey: String,
        selectedModel: String,
        fetchedModels: List<String>
    ): CustomProviderEntity = withContext(Dispatchers.IO) {
        val cleanName = name.trim().ifBlank { "Custom Provider" }
        val cleanUrl = baseUrl.trim()
        val cleanKey = apiKey.trim()
        val cleanModel = selectedModel.trim()
        val entity = CustomProviderEntity(
            id = id,
            name = cleanName,
            baseUrl = cleanUrl,
            apiKey = cleanKey,
            selectedModel = cleanModel,
            fetchedModelsCsv = fetchedModels.joinToString("\n"),
            updatedAt = System.currentTimeMillis()
        )
        val savedId = dao.insertCustomProvider(entity)
        val finalId = if (id > 0L) id else savedId
        entity.copy(id = finalId)
    }

    suspend fun deleteCustomProvider(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteCustomProvider(id)
    }

    // --- Password Manager ---
    suspend fun savePasswordEntry(
        id: Long = 0,
        siteName: String,
        siteUrl: String,
        username: String,
        password: String,
        brand: PasswordServiceBrand? = null,
        localIconPath: String? = null,
        notes: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val cleanSite = siteName.trim()
        val cleanUrl = siteUrl.trim()
        val cleanUser = username.trim()
        val resolvedBrand = brand ?: PasswordServiceBrand.detectFrom(cleanSite, cleanUrl)
        val encrypted = VaultCryptoHelper.encrypt(password)
        dao.insertPasswordEntry(
            PasswordEntryEntity(
                id = id,
                siteName = cleanSite.ifBlank { cleanUser },
                siteUrl = cleanUrl,
                username = cleanUser,
                encryptedPassword = encrypted,
                brandId = resolvedBrand.id,
                localIconPath = localIconPath,
                notes = notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePasswordEntry(id: Long) = withContext(Dispatchers.IO) {
        dao.deletePasswordEntry(id)
    }

    // --- Custom AI Bots ---
    suspend fun saveCustomBot(
        id: Long = 0,
        name: String,
        prompt: String,
        iconOption: BotIconOption,
        accentArgb: Long = iconOption.accentArgb,
        knowledgeSources: List<BotKnowledgeSource> = emptyList(),
        isPinnedToToolbar: Boolean = true,
        groupId: Long? = null
    ): Long = withContext(Dispatchers.IO) {
        val cleanName = name.trim().ifBlank { "مساعد مخصص" }
        val cleanPrompt = prompt.trim()
        dao.saveCustomBotPreservingGroup(
            CustomBotEntity(
                id = id,
                name = cleanName,
                prompt = cleanPrompt,
                iconId = iconOption.id,
                accentArgb = accentArgb,
                knowledgeSourcesJson = BotKnowledgeSource.listToJson(knowledgeSources),
                isPinnedToToolbar = isPinnedToToolbar,
                groupId = groupId,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleBotPinnedToToolbar(bot: CustomBotItem) = withContext(Dispatchers.IO) {
        dao.toggleCustomBotPinned(bot.id)
    }

    suspend fun deleteCustomBot(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteCustomBot(id)
    }

    suspend fun saveBotGroup(id: Long = 0, name: String, accentArgb: Long = 0xFF659BF5): Long = withContext(Dispatchers.IO) {
        dao.insertBotGroup(BotGroupEntity(id = id, name = name.trim().ifBlank { "مجموعة بوتات" }, accentArgb = accentArgb))
    }

    suspend fun deleteBotGroup(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteBotGroupAndUnassign(id)
    }

    suspend fun setCustomBotGroup(botId: Long, groupId: Long?) = withContext(Dispatchers.IO) {
        dao.assignCustomBotGroup(botId, groupId)
    }

    suspend fun toggleBotVisibility(id: Long) = withContext(Dispatchers.IO) { dao.toggleCustomBotVisibility(id) }
    suspend fun toggleGroupVisibility(id: Long) = withContext(Dispatchers.IO) { dao.toggleBotGroupVisibility(id) }
    suspend fun reorderGroupBots(id: Long, botIds: List<Long>) = withContext(Dispatchers.IO) { dao.reorderGroupBots(id, botIds) }
    suspend fun createWritingBotGroup(isAr: Boolean): Long = withContext(Dispatchers.IO) {
        val bots = com.example.data.model.writingBotTemplates(isAr).map { bot ->
            CustomBotEntity(name = bot.name, prompt = bot.prompt, iconId = bot.iconOption.id, accentArgb = bot.accentArgb, isPinnedToToolbar = false, sortOrder = bot.sortOrder)
        }
        dao.createBotGroupWithMembers(BotGroupEntity(name = if (isAr) "كتابة" else "Writing"), bots)
    }

    // --- Smart Suggestions + Spell Correction + Cross-Layout Auto-Switch Detection ---
    suspend fun glideCandidates(path: String, language: KeyboardLanguage): List<String> = withContext(Dispatchers.IO) {
        val normalizedPath = normalizeForMatch(path, language)
        if (normalizedPath.length < 2) return@withContext emptyList()
        val imported = importedDictionaries?.glideWords(normalizedPath.take(1), language).orEmpty()
        val seed = when (language) {
            KeyboardLanguage.ARABIC -> com.example.data.local.SeedDictionary.arabicCoreWords
            KeyboardLanguage.ENGLISH -> com.example.data.local.SeedDictionary.englishCoreWords
            KeyboardLanguage.FRENCH -> com.example.data.local.SeedDictionary.frenchCoreWords
            KeyboardLanguage.SPANISH -> com.example.data.local.SeedDictionary.spanishCoreWords
            KeyboardLanguage.TURKISH -> com.example.data.local.SeedDictionary.turkishCoreWords
        }
        com.example.ime.GlideWordMatcher.rank(normalizedPath, imported + seed.map { it to 0 }) {
            normalizeForMatch(it, language)
        }
    }

    suspend fun getSuggestions(
        composingWord: String,
        previousWord: String?,
        activeLanguage: KeyboardLanguage,
        enabledLanguages: List<KeyboardLanguage>,
        autoSwitchEnabled: Boolean,
        previousPreviousWord: String? = null
    ): List<SuggestionCandidate> = withContext(Dispatchers.IO) {
        val query = composingWord.trim()
        val prevNorm = previousWord?.let { normalizeForMatch(it, activeLanguage) }
        val prevPrevNorm = previousPreviousWord?.let { normalizeForMatch(it, activeLanguage) }
        if (query.isEmpty()) {
            if (prevNorm.isNullOrBlank()) return@withContext emptyList()
            val predictions = getSequencePredictions(prevNorm, prevPrevNorm, activeLanguage)
            return@withContext predictions.take(4).map {
                SuggestionCandidate(text = it.nextWord, replacesComposing = false, isLearned = true)
            }
        }

        val normalizedQuery = normalizeForMatch(query, activeLanguage)
        val results = mutableListOf<SuggestionCandidate>()
        val links = if (!prevNorm.isNullOrBlank()) {
            getSequencePredictions(prevNorm, prevPrevNorm, activeLanguage)
        } else {
            emptyList()
        }
        links.asSequence()
            .filter { normalizeForMatch(it.nextWord, activeLanguage).startsWith(normalizedQuery) }
            .distinctBy { normalizeForMatch(it.nextWord, activeLanguage) }
            .forEach { results.add(SuggestionCandidate(text = it.nextWord, replacesComposing = true, isLearned = true)) }

        val learnedWords = if (activeLanguage == KeyboardLanguage.ARABIC) {
            dao.getTopWordsForLanguage(activeLanguage.code, 400)
                .filter { normalizeForMatch(it.word, activeLanguage).startsWith(normalizedQuery) }
                .sortedWith(compareByDescending<LearnedWordEntity> { it.isUserAdded }.thenByDescending { it.frequency }.thenByDescending { it.lastUsedAt })
                .take(8)
        } else {
            dao.searchWordsByPrefix(query.lowercase(), activeLanguage.code, 8)
        }
        learnedWords.forEach { entity ->
            if (results.none { normalizeForMatch(it.text, activeLanguage) == normalizeForMatch(entity.word, activeLanguage) }) {
                results.add(SuggestionCandidate(text = entity.word, replacesComposing = true, isLearned = true))
            }
        }

        val imported = importedDictionaries?.search(normalizedQuery, activeLanguage).orEmpty()
        val newImported = imported.filter { word ->
            results.none { normalizeForMatch(it.text, activeLanguage) == normalizeForMatch(word, activeLanguage) }
        }.distinctBy { normalizeForMatch(it, activeLanguage) }.map { SuggestionCandidate(text = it) }
        results.addAll(minOf(results.size, 3), newImported)

        if (autoSwitchEnabled && query.length >= 3 && learnedWords.isEmpty() && imported.isEmpty()) {
            if (activeLanguage == KeyboardLanguage.ARABIC && enabledLanguages.contains(KeyboardLanguage.ENGLISH)) {
                val mapped = mapArabicKeysToEnglish(query).lowercase()
                dao.searchWordsByPrefix(mapped, KeyboardLanguage.ENGLISH.code, 2).firstOrNull()?.let { match ->
                    results.add(0, SuggestionCandidate(match.word, isSpellCorrection = true, targetLanguageSwitch = KeyboardLanguage.ENGLISH))
                }
            } else if (activeLanguage != KeyboardLanguage.ARABIC && enabledLanguages.contains(KeyboardLanguage.ARABIC)) {
                val mapped = mapEnglishKeysToArabic(query)
                dao.getTopWordsForLanguage(KeyboardLanguage.ARABIC.code, 400)
                    .firstOrNull { normalizeForMatch(it.word, KeyboardLanguage.ARABIC).startsWith(normalizeForMatch(mapped, KeyboardLanguage.ARABIC)) }
                    ?.let { match -> results.add(0, SuggestionCandidate(match.word, isSpellCorrection = true, targetLanguageSwitch = KeyboardLanguage.ARABIC, isLearned = true)) }
            }
        }

        if (results.size < 3 && query.length >= 3) {
            val fuzzy = dao.getTopWordsForLanguage(activeLanguage.code, 250)
                .asSequence()
                .map { it to normalizeForMatch(it.word, activeLanguage) }
                .filter { (_, norm) -> abs(norm.length - normalizedQuery.length) <= 2 }
                .map { (entity, norm) ->
                    val distance = if (activeLanguage == KeyboardLanguage.ARABIC && adjacentTransposition(normalizedQuery, norm)) 1
                        else levenshtein(normalizedQuery, norm)
                    entity to distance
                }
                .filter { (_, dist) -> dist in 1..2 }
                .sortedWith(compareBy<Pair<LearnedWordEntity, Int>> { it.second }.thenByDescending { it.first.frequency }.thenByDescending { it.first.lastUsedAt })
                .take(3 - results.size)
                .toList()
            fuzzy.forEach { (entity, _) ->
                if (results.none { normalizeForMatch(it.text, activeLanguage) == normalizeForMatch(entity.word, activeLanguage) }) {
                    results.add(SuggestionCandidate(entity.word, isSpellCorrection = true, isLearned = true))
                }
            }
        }

        if (results.size < 4 && activeLanguage != KeyboardLanguage.ARABIC) {
            dao.searchWordsAnyLanguage(query.lowercase(), 4).forEach { entity ->
                val target = KeyboardLanguage.fromCode(entity.languageCode)
                if (enabledLanguages.contains(target) && results.none { normalizeForMatch(it.text, target) == normalizeForMatch(entity.word, target) }) {
                    results.add(SuggestionCandidate(entity.word, targetLanguageSwitch = if (target != activeLanguage && autoSwitchEnabled) target else null, isLearned = true))
                }
            }
        }
        results.take(4)
    }

    fun detectLanguageOfText(
        text: String,
        current: KeyboardLanguage,
        enabled: List<KeyboardLanguage>
    ): KeyboardLanguage {
        val arabicCount = text.count { it in '\u0600'..'\u06FF' }
        val latinCount = text.count { it in 'a'..'z' || it in 'A'..'Z' }
        return when {
            arabicCount > latinCount && enabled.contains(KeyboardLanguage.ARABIC) -> KeyboardLanguage.ARABIC
            latinCount > arabicCount -> {
                if (current != KeyboardLanguage.ARABIC && enabled.contains(current)) current
                else enabled.firstOrNull { !it.isRtl } ?: current
            }
            else -> current
        }
    }

    private fun detectLanguageOfWord(
        word: String,
        activeLanguage: KeyboardLanguage,
        enabledLanguages: List<KeyboardLanguage>
    ): KeyboardLanguage {
        val hasArabic = word.any { it in '\u0600'..'\u06FF' }
        if (hasArabic && enabledLanguages.contains(KeyboardLanguage.ARABIC)) {
            return KeyboardLanguage.ARABIC
        }
        val hasLatin = word.any { it in 'a'..'z' || it in 'A'..'Z' }
        if (hasLatin && activeLanguage.isRtl) {
            return enabledLanguages.firstOrNull { !it.isRtl } ?: KeyboardLanguage.ENGLISH
        }
        return activeLanguage
    }

    private fun adjacentTransposition(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        val first = a.indices.firstOrNull { a[it] != b[it] } ?: return false
        val second = first + 1
        return second < a.length && a[first] == b[second] && a[second] == b[first] &&
            (second + 1 until a.length).all { a[it] == b[it] }
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }

    private fun mapArabicKeysToEnglish(text: String): String {
        val map = mapOf(
            'ض' to 'q', 'ص' to 'w', 'ث' to 'e', 'ق' to 'r', 'ف' to 't', 'غ' to 'y', 'ع' to 'u', 'ه' to 'i', 'خ' to 'o', 'ح' to 'p',
            'ش' to 'a', 'س' to 's', 'ي' to 'd', 'ب' to 'f', 'ل' to 'g', 'ا' to 'h', 'ت' to 'j', 'ن' to 'k', 'م' to 'l',
            'ئ' to 'z', 'ء' to 'x', 'ؤ' to 'c', 'ر' to 'v', 'ى' to 'n', 'ة' to 'm', 'و' to ',', 'ز' to '.'
        )
        return text.map { map[it] ?: it }.joinToString("")
    }

    private fun mapEnglishKeysToArabic(text: String): String {
        val map = mapOf(
            'q' to 'ض', 'w' to 'ص', 'e' to 'ث', 'r' to 'ق', 't' to 'ف', 'y' to 'غ', 'u' to 'ع', 'i' to 'ه', 'o' to 'خ', 'p' to 'ح',
            'a' to 'ش', 's' to 'س', 'd' to 'ي', 'f' to 'ب', 'g' to 'ل', 'h' to 'ا', 'j' to 'ت', 'k' to 'ن', 'l' to 'م',
            'z' to 'ئ', 'x' to 'ء', 'c' to 'ؤ', 'v' to 'ر', 'b' to 'ل', 'n' to 'ى', 'm' to 'ة'
        )
        return text.lowercase().map { map[it] ?: it }.joinToString("")
    }
}
