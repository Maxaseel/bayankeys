package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transcription_history")
data class TranscriptionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalName: String,
    val createdAt: Long = System.currentTimeMillis(),
    val language: String,
    val transcript: String,
    val wordsJson: String,
    val mediaUri: String? = null,
    val durationMs: Long? = null,
    @ColumnInfo(defaultValue = "0") val favorite: Boolean = false,
    @ColumnInfo(defaultValue = "'{}'") val speakerNames: String = "{}",
    @ColumnInfo(defaultValue = "'{}'") val cueTimingEdits: String = "{}"
)
