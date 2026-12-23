package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ClipboardEntity::class,
        LearnedWordEntity::class,
        WordBigramEntity::class,
        CustomProviderEntity::class,
        PasswordEntryEntity::class,
        CustomBotEntity::class,
        BotGroupEntity::class,
        TranscriptionHistoryEntity::class,
        NoteFolderEntity::class,
        NoteEntity::class
    ],
    version = 14,
    exportSchema = false
)
abstract class BayanDatabase : RoomDatabase() {
    abstract fun bayanDao(): BayanDao

    companion object {
        @Volatile
        private var INSTANCE: BayanDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_providers (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        baseUrl TEXT NOT NULL,
                        apiKey TEXT NOT NULL,
                        selectedModel TEXT NOT NULL,
                        fetchedModelsCsv TEXT NOT NULL DEFAULT '',
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS password_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        siteName TEXT NOT NULL,
                        siteUrl TEXT NOT NULL DEFAULT '',
                        username TEXT NOT NULL,
                        encryptedPassword TEXT NOT NULL,
                        brandId TEXT NOT NULL DEFAULT 'custom',
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_bots (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        prompt TEXT NOT NULL,
                        iconId TEXT NOT NULL DEFAULT 'bot_chat',
                        accentArgb INTEGER NOT NULL DEFAULT 4282090230,
                        knowledgeSourcesJson TEXT NOT NULL DEFAULT '[]',
                        isPinnedToToolbar INTEGER NOT NULL DEFAULT 1,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE password_entries ADD COLUMN localIconPath TEXT")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clipboard_items ADD COLUMN pinOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE clipboard_items SET pinOrder = timestamp WHERE isPinned = 1")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clipboard_items ADD COLUMN pinXdp REAL NOT NULL DEFAULT -1.0")
                db.execSQL("ALTER TABLE clipboard_items ADD COLUMN pinYdp REAL NOT NULL DEFAULT -1.0")
                db.execSQL("ALTER TABLE clipboard_items ADD COLUMN pinWidthDp REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE password_entries ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS transcription_history (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    originalName TEXT NOT NULL,
                    createdAt INTEGER NOT NULL,
                    language TEXT NOT NULL,
                    transcript TEXT NOT NULL,
                    wordsJson TEXT NOT NULL
                )""")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE custom_bots_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    prompt TEXT NOT NULL,
                    iconId TEXT NOT NULL,
                    accentArgb INTEGER NOT NULL,
                    knowledgeSourcesJson TEXT NOT NULL,
                    isPinnedToToolbar INTEGER NOT NULL,
                    groupId INTEGER DEFAULT NULL,
                    updatedAt INTEGER NOT NULL
                )""")
                db.execSQL("""INSERT INTO custom_bots_new (
                    id, name, prompt, iconId, accentArgb, knowledgeSourcesJson,
                    isPinnedToToolbar, groupId, updatedAt
                ) SELECT id, name, prompt, iconId, accentArgb, knowledgeSourcesJson,
                    isPinnedToToolbar, NULL, updatedAt FROM custom_bots""")
                db.execSQL("DROP TABLE custom_bots")
                db.execSQL("ALTER TABLE custom_bots_new RENAME TO custom_bots")
                db.execSQL("""CREATE TABLE IF NOT EXISTS bot_groups (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    accentArgb INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL
                )""")
            }
        }

        internal val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE custom_bots ADD COLUMN isVisible INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE custom_bots ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bot_groups ADD COLUMN isVisible INTEGER NOT NULL DEFAULT 1")
            }
        }

        internal val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clipboard_items ADD COLUMN shortcut TEXT NOT NULL DEFAULT ''")
            }
        }

        internal val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transcription_history ADD COLUMN mediaUri TEXT")
                db.execSQL("ALTER TABLE transcription_history ADD COLUMN durationMs INTEGER")
                db.execSQL("ALTER TABLE transcription_history ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transcription_history ADD COLUMN speakerNames TEXT NOT NULL DEFAULT '{}'")
                db.execSQL("ALTER TABLE transcription_history ADD COLUMN cueTimingEdits TEXT NOT NULL DEFAULT '{}'")
            }
        }

        internal val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS note_folders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_note_folders_name ON note_folders (name)")
                db.execSQL("CREATE TABLE IF NOT EXISTS notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, folderId INTEGER, isPinned INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
            }
        }

        fun getInstance(context: Context): BayanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BayanDatabase::class.java,
                    "bayan_keyboard.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
