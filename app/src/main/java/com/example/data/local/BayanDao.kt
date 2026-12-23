package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BayanDao {

    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC, id DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM note_folders ORDER BY name COLLATE NOCASE, id")
    fun observeNoteFolders(): Flow<List<NoteFolderEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getNotesOnce(): List<NoteEntity>

    @Query("SELECT * FROM note_folders")
    suspend fun getNoteFoldersOnce(): List<NoteFolderEntity>

    @Transaction
    suspend fun getNotesSnapshot(): Pair<List<NoteFolderEntity>, List<NoteEntity>> =
        getNoteFoldersOnce() to getNotesOnce()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteFolder(folder: NoteFolderEntity): Long

    @Insert
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity): Int

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setNotePinned(id: Long, pinned: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun moveNote(id: Long, folderId: Long?, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    @Query("DELETE FROM notes")
    suspend fun clearNotes()

    @Query("DELETE FROM note_folders")
    suspend fun clearNoteFolders()

    // --- Clipboard ---
    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, CASE WHEN isPinned = 1 THEN pinOrder ELSE 0 END ASC, timestamp DESC")
    fun observeClipboardItems(): Flow<List<ClipboardEntity>>

    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, CASE WHEN isPinned = 1 THEN pinOrder ELSE 0 END ASC, timestamp DESC LIMIT :limit")
    suspend fun getClipboardItemsOnce(limit: Int = 60): List<ClipboardEntity>

    @Query("SELECT * FROM clipboard_items WHERE text = :text LIMIT 1")
    suspend fun findClipboardByText(text: String): ClipboardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClipboardItem(item: ClipboardEntity): Long

    @Transaction
    suspend fun captureClipboardText(text: String) {
        val existing = findClipboardByText(text)
        if (existing != null) touchClipboardTimestamp(existing.id)
        else insertClipboardItem(ClipboardEntity(text = text, isPinned = false))
    }

    @Query("UPDATE clipboard_items SET isPinned = :pinned, timestamp = :timestamp, pinOrder = :pinOrder WHERE id = :id")
    suspend fun updateClipboardPinned(id: Long, pinned: Boolean, pinOrder: Long = 0L, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE clipboard_items SET pinOrder = :pinOrder WHERE id = :id")
    suspend fun updateClipboardPinOrder(id: Long, pinOrder: Long)

    @Query("UPDATE clipboard_items SET shortcut = :shortcut WHERE id = :id AND isPinned = 1")
    suspend fun updatePinnedShortcut(id: Long, shortcut: String)

    @Query("UPDATE clipboard_items SET pinXdp = :xDp, pinYdp = :yDp, pinWidthDp = :widthDp, pinOrder = :order WHERE id = :id AND isPinned = 1")
    suspend fun updatePinnedClipboardPlacement(id: Long, xDp: Float, yDp: Float, widthDp: Float, order: Long)

    @Transaction
    suspend fun savePinnedClipboardPlacements(placements: List<PinnedClipboardPlacement>) {
        placements.forEach { placement ->
            updatePinnedClipboardPlacement(
                id = placement.id,
                xDp = placement.xDp,
                yDp = placement.yDp,
                widthDp = placement.widthDp,
                order = placement.order
            )
        }
    }

    @Query("UPDATE clipboard_items SET timestamp = :timestamp WHERE id = :id")
    suspend fun touchClipboardTimestamp(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    suspend fun deleteClipboardItem(id: Long)

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0")
    suspend fun clearUnpinnedClipboard()

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0 AND timestamp <= :cutoff")
    suspend fun deleteExpiredClipboard(cutoff: Long)

    @Query("SELECT * FROM clipboard_items WHERE isPinned = 1 ORDER BY pinOrder ASC, timestamp DESC")
    suspend fun getPinnedClipboardItems(): List<ClipboardEntity>

    @Query("DELETE FROM clipboard_items WHERE isPinned = 1")
    suspend fun clearPinnedClipboard()

    // --- Learned Words & Suggestions ---
    @Query("SELECT * FROM learned_words ORDER BY isUserAdded DESC, frequency DESC, lastUsedAt DESC")
    fun observeLearnedWords(): Flow<List<LearnedWordEntity>>

    @Query("SELECT COUNT(*) FROM learned_words")
    fun observeLearnedWordsCount(): Flow<Int>

    @Query("SELECT * FROM learned_words")
    suspend fun getAllLearnedWords(): List<LearnedWordEntity>

    @Query("SELECT * FROM learned_words WHERE languageCode = :languageCode AND word = :word LIMIT 1")
    suspend fun getWord(word: String, languageCode: String): LearnedWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWord(entity: LearnedWordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWordsIgnore(entities: List<LearnedWordEntity>)

    @Query(
        """
        SELECT * FROM learned_words
        WHERE languageCode = :languageCode AND word LIKE :prefix || '%'
        ORDER BY frequency DESC, lastUsedAt DESC
        LIMIT :limit
        """
    )
    suspend fun searchWordsByPrefix(
        prefix: String,
        languageCode: String,
        limit: Int = 8
    ): List<LearnedWordEntity>

    @Query(
        """
        SELECT * FROM learned_words
        WHERE word LIKE :prefix || '%'
        ORDER BY frequency DESC, lastUsedAt DESC
        LIMIT :limit
        """
    )
    suspend fun searchWordsAnyLanguage(prefix: String, limit: Int = 8): List<LearnedWordEntity>

    @Query(
        """
        SELECT * FROM learned_words
        WHERE languageCode = :languageCode
        ORDER BY frequency DESC, lastUsedAt DESC
        LIMIT :limit
        """
    )
    suspend fun getTopWordsForLanguage(languageCode: String, limit: Int = 250): List<LearnedWordEntity>

    @Query("DELETE FROM learned_words WHERE word = :word AND languageCode = :languageCode")
    suspend fun deleteLearnedWord(word: String, languageCode: String)

    @Query("DELETE FROM learned_words WHERE isUserAdded = 1 OR frequency >= 1")
    suspend fun clearAllLearnedWords()

    // --- Bigrams (Next Word Prediction) ---
    @Query(
        """
        SELECT * FROM word_bigrams
        WHERE prevWord = :prevWord AND languageCode = :languageCode
        ORDER BY frequency DESC, lastUsedAt DESC
        LIMIT :limit
        """
    )
    suspend fun getNextWordPredictions(
        prevWord: String,
        languageCode: String,
        limit: Int = 5
    ): List<WordBigramEntity>

    @Query("SELECT * FROM word_bigrams WHERE prevWord = :prevWord AND nextWord = :nextWord AND languageCode = :languageCode LIMIT 1")
    suspend fun getBigram(prevWord: String, nextWord: String, languageCode: String): WordBigramEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBigram(entity: WordBigramEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBigrams(entities: List<WordBigramEntity>)

    @Query("SELECT * FROM word_bigrams WHERE languageCode = :languageCode")
    suspend fun getAllBigrams(languageCode: String): List<WordBigramEntity>

    @Query("SELECT * FROM word_bigrams")
    suspend fun getAllBigrams(): List<WordBigramEntity>

    @Query("DELETE FROM word_bigrams WHERE prevWord = :prevWord AND nextWord = :nextWord AND languageCode = :languageCode")
    suspend fun deleteBigram(prevWord: String, nextWord: String, languageCode: String)

    @Query("DELETE FROM word_bigrams")
    suspend fun clearAllBigrams()

    @Transaction
    suspend fun restoreBackupRows(
        words: List<LearnedWordEntity>?,
        bigrams: List<WordBigramEntity>?,
        pinned: List<ClipboardEntity>?,
        passwords: List<PasswordEntryEntity>?,
        providers: List<CustomProviderEntity>?,
        noteFolders: List<NoteFolderEntity>? = null,
        notes: List<NoteEntity>? = null
    ) {
        if (providers != null) {
            clearCustomProviders()
            providers.forEach { insertCustomProvider(it) }
        }
        if (words != null) {
            clearAllLearnedWords()
            if (words.isNotEmpty()) insertWordsIgnore(words)
            clearAllBigrams()
            if (!bigrams.isNullOrEmpty()) insertBigrams(bigrams)
        }
        if (pinned != null) {
            clearPinnedClipboard()
            pinned.forEach { insertClipboardItem(it) }
        }
        if (passwords != null) {
            clearAllPasswordEntries()
            passwords.forEach { insertPasswordEntry(it) }
        }
        if (notes != null && noteFolders != null) {
            clearNotes()
            clearNoteFolders()
            noteFolders.forEach { insertNoteFolder(it) }
            notes.forEach { insertNote(it) }
        }
    }

    // --- Saved Custom AI Providers ---
    @Query("SELECT * FROM custom_providers ORDER BY updatedAt DESC")
    fun observeCustomProviders(): Flow<List<CustomProviderEntity>>

    @Query("SELECT * FROM custom_providers WHERE id = :id LIMIT 1")
    suspend fun getCustomProviderById(id: Long): CustomProviderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomProvider(provider: CustomProviderEntity): Long

    @Query("DELETE FROM custom_providers")
    suspend fun clearCustomProviders()

    @Query("DELETE FROM custom_providers WHERE id = :id")
    suspend fun deleteCustomProvider(id: Long)

    // --- Password Manager ---
    @Query("SELECT * FROM password_entries ORDER BY updatedAt DESC")
    fun observePasswordEntries(): Flow<List<PasswordEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPasswordEntry(entry: PasswordEntryEntity): Long

    @Query("SELECT * FROM password_entries ORDER BY updatedAt DESC")
    suspend fun getAllPasswordEntries(): List<PasswordEntryEntity>

    @Query("DELETE FROM password_entries")
    suspend fun clearAllPasswordEntries()

    @Query("DELETE FROM password_entries WHERE id = :id")
    suspend fun deletePasswordEntry(id: Long)

    // --- Transcription history ---
    @Query("SELECT * FROM transcription_history ORDER BY createdAt DESC, id DESC")
    fun observeTranscriptionHistory(): Flow<List<TranscriptionHistoryEntity>>

    @Query("SELECT * FROM transcription_history WHERE id = :id LIMIT 1")
    suspend fun getTranscriptionById(id: Long): TranscriptionHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTranscription(entity: TranscriptionHistoryEntity): Long

    @Query("UPDATE transcription_history SET favorite = NOT favorite WHERE id = :id")
    suspend fun toggleTranscriptionFavorite(id: Long)

    @Query("SELECT COUNT(*) FROM transcription_history WHERE mediaUri = :uri")
    suspend fun countTranscriptionMediaReferences(uri: String): Int

    @Query("UPDATE transcription_history SET speakerNames = :names, cueTimingEdits = :edits WHERE id = :id")
    suspend fun updateTranscriptionReview(id: Long, names: String, edits: String)

    @Query("UPDATE transcription_history SET transcript = :transcript, cueTimingEdits = :edits WHERE id = :id")
    suspend fun updateTranscriptCue(id: Long, transcript: String, edits: String)

    @Query("DELETE FROM transcription_history WHERE id = :id")
    suspend fun deleteTranscription(id: Long)

    // --- Custom AI Bots ---
    @Query("SELECT * FROM custom_bots ORDER BY isPinnedToToolbar DESC, updatedAt DESC")
    fun observeCustomBots(): Flow<List<CustomBotEntity>>

    @Query("SELECT * FROM custom_bots WHERE id = :id LIMIT 1")
    suspend fun getCustomBotById(id: Long): CustomBotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomBot(bot: CustomBotEntity): Long

    @Transaction
    suspend fun saveCustomBotPreservingGroup(bot: CustomBotEntity): Long {
        require(bot.groupId == null || getBotGroupById(bot.groupId) != null) { "Bot group no longer exists" }
        val previous = if (bot.id != 0L) getCustomBotById(bot.id) else null
        val previousGroupId = previous?.groupId
        val groupId = bot.groupId ?: previousGroupId?.takeIf { getBotGroupById(it) != null }
        return insertCustomBot(bot.copy(groupId = groupId, isVisible = previous?.isVisible ?: bot.isVisible, sortOrder = previous?.sortOrder ?: bot.sortOrder))
    }

    @Query("UPDATE custom_bots SET isPinnedToToolbar = NOT isPinnedToToolbar, updatedAt = :updatedAt WHERE id = :id")
    suspend fun toggleCustomBotPinned(id: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE custom_bots SET isVisible = NOT isVisible WHERE id = :id")
    suspend fun toggleCustomBotVisibility(id: Long)

    @Query("UPDATE bot_groups SET isVisible = NOT isVisible WHERE id = :id")
    suspend fun toggleBotGroupVisibility(id: Long)

    @Query("SELECT id FROM custom_bots WHERE groupId = :groupId")
    suspend fun getBotIdsInGroup(groupId: Long): List<Long>

    @Query("UPDATE custom_bots SET sortOrder = :position WHERE id = :botId AND groupId = :groupId")
    suspend fun updateBotOrder(groupId: Long, botId: Long, position: Int)

    @Transaction
    suspend fun reorderGroupBots(groupId: Long, botIds: List<Long>) {
        require(botIds.size == botIds.toSet().size && botIds.toSet() == getBotIdsInGroup(groupId).toSet()) { "Group members changed" }
        botIds.forEachIndexed { position, id -> updateBotOrder(groupId, id, position) }
    }

    @Query("DELETE FROM custom_bots WHERE id = :id")
    suspend fun deleteCustomBot(id: Long)

    @Query("SELECT * FROM bot_groups ORDER BY updatedAt DESC, id DESC")
    fun observeBotGroups(): Flow<List<BotGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBotGroup(group: BotGroupEntity): Long

    @Transaction
    suspend fun createBotGroupWithMembers(group: BotGroupEntity, bots: List<CustomBotEntity>): Long {
        val groupId = insertBotGroup(group)
        bots.forEach { insertCustomBot(it.copy(id = 0, groupId = groupId)) }
        return groupId
    }

    @Query("SELECT * FROM bot_groups WHERE id = :id LIMIT 1")
    suspend fun getBotGroupById(id: Long): BotGroupEntity?

    @Query("DELETE FROM bot_groups WHERE id = :id")
    suspend fun deleteBotGroup(id: Long)

    @Query("UPDATE custom_bots SET groupId = NULL WHERE groupId = :id")
    suspend fun clearBotGroup(id: Long)

    @Transaction
    suspend fun deleteBotGroupAndUnassign(id: Long) {
        clearBotGroup(id)
        deleteBotGroup(id)
    }

    @Query("UPDATE custom_bots SET groupId = :groupId, updatedAt = :updatedAt WHERE id = :botId")
    suspend fun setCustomBotGroup(botId: Long, groupId: Long?, updatedAt: Long = System.currentTimeMillis())

    @Transaction
    suspend fun assignCustomBotGroup(botId: Long, groupId: Long?) {
        require(getCustomBotById(botId) != null) { "Bot no longer exists" }
        require(groupId == null || getBotGroupById(groupId) != null) { "Bot group no longer exists" }
        setCustomBotGroup(botId, groupId)
    }
}
