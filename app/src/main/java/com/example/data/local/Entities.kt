package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "note_folders", indices = [Index(value = ["name"], unique = true)])
data class NoteFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val folderId: Long? = null,
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "clipboard_items",
    indices = [Index(value = ["isPinned", "timestamp"])]
)
data class ClipboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val pinOrder: Long = 0L,
    @ColumnInfo(defaultValue = "-1.0") val pinXdp: Float = -1f,
    @ColumnInfo(defaultValue = "-1.0") val pinYdp: Float = -1f,
    @ColumnInfo(defaultValue = "0.0") val pinWidthDp: Float = 0f,
    @ColumnInfo(defaultValue = "''") val shortcut: String = ""
)

data class PinnedClipboardPlacement(
    val id: Long,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val order: Long
)

@Entity(
    tableName = "learned_words",
    primaryKeys = ["word", "languageCode"],
    indices = [Index(value = ["languageCode", "frequency"])]
)
data class LearnedWordEntity(
    val word: String,
    val languageCode: String,
    val frequency: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis(),
    val isUserAdded: Boolean = false
)

@Entity(
    tableName = "word_bigrams",
    primaryKeys = ["prevWord", "nextWord", "languageCode"]
)
data class WordBigramEntity(
    val prevWord: String,
    val nextWord: String,
    val languageCode: String,
    val frequency: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_providers")
data class CustomProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val selectedModel: String,
    val fetchedModelsCsv: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun fetchedModelsList(): List<String> =
        fetchedModelsCsv.split("\n").map { it.trim() }.filter { it.isNotBlank() }.distinct()
}

@Entity(tableName = "password_entries")
data class PasswordEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val siteName: String,
    val siteUrl: String = "",
    val username: String,
    val encryptedPassword: String,
    val brandId: String = "custom",
    val localIconPath: String? = null,
    @ColumnInfo(defaultValue = "''") val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_bots")
data class CustomBotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val prompt: String,
    val iconId: String = "bot_chat",
    val accentArgb: Long = 0xFF3B82F6,
    val knowledgeSourcesJson: String = "[]",
    val isPinnedToToolbar: Boolean = true,
    @ColumnInfo(defaultValue = "NULL") val groupId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "1") val isVisible: Boolean = true,
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0
)

@Entity(tableName = "bot_groups")
data class BotGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val accentArgb: Long = 0xFF659BF5,
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "1") val isVisible: Boolean = true
)
