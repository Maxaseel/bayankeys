package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BayanDao {

    // --- Clipboard ---
    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, CASE WHEN isPinned = 1 THEN pinOrder ELSE 0 END ASC, timestamp DESC")
    fun observeClipboardItems(): Flow<List<ClipboardEntity>>

    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, CASE WHEN isPinned = 1 THEN pinOrder ELSE 0 END ASC, timestamp DESC LIMIT :limit")
    suspend fun getClipboardItemsOnce(limit: Int = 60): List<ClipboardEntity>

    @Query("SELECT * FROM clipboard_items WHERE text = :text LIMIT 1")
    suspend fun findClipboardByText(text: String): ClipboardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClipboardItem(item: ClipboardEntity): Long

    @Query("UPDATE clipboard_items SET isPinned = :pinned, timestamp = :timestamp, pinOrder = :pinOrder WHERE id = :id")
    suspend fun updateClipboardPinned(id: Long, pinned: Boolean, pinOrder: Long = 0L, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE clipboard_items SET pinOrder = :pinOrder WHERE id = :id")
    suspend fun updateClipboardPinOrder(id: Long, pinOrder: Long)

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
        words: List<LearnedWordEntity>,
        bigrams: List<WordBigramEntity>,
        pinned: List<ClipboardEntity>,
        passwords: List<PasswordEntryEntity>,
        providers: List<CustomProviderEntity>?
    ) {
        if (providers != null) {
            clearCustomProviders()
            providers.forEach { insertCustomProvider(it) }
        }
        clearAllLearnedWords()
        if (words.isNotEmpty()) insertWordsIgnore(words)
        clearAllBigrams()
        if (bigrams.isNotEmpty()) insertBigrams(bigrams)
        clearPinnedClipboard()
        pinned.forEach { insertClipboardItem(it) }
        clearAllPasswordEntries()
        passwords.forEach { insertPasswordEntry(it) }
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

    @Query("DELETE FROM transcription_history WHERE id = :id")
    suspend fun deleteTranscription(id: Long)

    // --- Custom AI Bots ---
    @Query("SELECT * FROM custom_bots ORDER BY isPinnedToToolbar DESC, updatedAt DESC")
    fun observeCustomBots(): Flow<List<CustomBotEntity>>

    @Query("SELECT * FROM custom_bots WHERE id = :id LIMIT 1")
    suspend fun getCustomBotById(id: Long): CustomBotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomBot(bot: CustomBotEntity): Long

    @Query("DELETE FROM custom_bots WHERE id = :id")
    suspend fun deleteCustomBot(id: Long)

    @Query("SELECT * FROM bot_groups ORDER BY updatedAt DESC, id DESC")
    fun observeBotGroups(): Flow<List<BotGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBotGroup(group: BotGroupEntity): Long

    @Query("DELETE FROM bot_groups WHERE id = :id")
    suspend fun deleteBotGroup(id: Long)

    @Query("UPDATE custom_bots SET groupId = :groupId, updatedAt = :updatedAt WHERE id = :botId")
    suspend fun setCustomBotGroup(botId: Long, groupId: Long?, updatedAt: Long = System.currentTimeMillis())
}
