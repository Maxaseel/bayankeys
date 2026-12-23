package com.example.notes

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BayanDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.NoteFolderEntity
import com.example.data.local.ClipboardEntity
import com.example.ui.screens.NotesScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp")
class NotesTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var db: BayanDatabase
    @Before fun setup() { db = Room.inMemoryDatabaseBuilder(context, BayanDatabase::class.java).allowMainThreadQueries().build() }
    @After fun cleanup() { db.close() }

    @Test fun notesHeadersStayBelowSystemInsetsAcrossScreensAndDirections() {
        var topInset by mutableIntStateOf(80)
        var isAr by mutableStateOf(false)
        var showScreen by mutableStateOf(true)
        compose.setContent {
            if (showScreen) {
                CompositionLocalProvider(LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    MaterialTheme {
                        NotesScreen(isAr = isAr, dao = db.bayanDao(),
                            topInsets = WindowInsets(left = 0, top = topInset, right = 0, bottom = 0), onBack = {})
                    }
                }
            }
        }
        try {
            fun belowInset(tag: String, inset: Int): Float {
                val node = compose.onNodeWithTag(tag)
                node.assertIsDisplayed()
                val top = node.fetchSemanticsNode().boundsInRoot.top
                assertTrue("$tag should be below $inset px", top >= inset)
                return top
            }
            val initialTop = belowInset("note_add", 80)
            belowInset("note_add_folder", 80)
            compose.onNodeWithTag("note_add_folder").performClick()
            belowInset("note_folder_name", 80)
            compose.onNodeWithText("Cancel").performClick()
            compose.onNodeWithTag("note_add").performClick()
            belowInset("note_save", 80)
            compose.runOnIdle { topInset = 120 }
            belowInset("note_save", 120)
            compose.onNodeWithContentDescription("Back").performClick()
            compose.runOnIdle { isAr = true; topInset = 80 }
            belowInset("note_add", 80)
            belowInset("note_add_folder", 80)
            compose.onNodeWithTag("note_add").performClick()
            belowInset("note_save", 80)
            compose.onNodeWithContentDescription("رجوع").performClick()
            compose.runOnIdle { topInset = 0 }
            assertEquals(initialTop - 80f, compose.onNodeWithTag("note_add").fetchSemanticsNode().boundsInRoot.top, 1f)
        } finally {
            compose.runOnIdle { showScreen = false }
            compose.waitForIdle()
        }
    }

    @Test fun createFolderAndNoteThenPinMoveCopyEditAndDelete() {
        val dao = db.bayanDao()
        var showScreen by mutableStateOf(true)
        compose.setContent { if (showScreen) MaterialTheme { NotesScreen(isAr = false, dao = dao, onBack = {}) } }
        try {
            compose.onNodeWithTag("note_add_folder").performClick()
            compose.onNodeWithTag("note_folder_name").performTextInput("Work")
            compose.onNodeWithTag("note_folder_save").performClick()
            compose.waitUntil(5000) { runBlocking { dao.getNoteFoldersOnce().isNotEmpty() } }
            compose.onNodeWithTag("note_add").performClick()
            compose.onNodeWithTag("note_title").performTextInput("Meeting")
            compose.onNodeWithTag("note_content").performTextInput("Bring notes")
            compose.onNodeWithTag("note_save").performClick()
            compose.waitUntil(5000) { runBlocking { dao.getNotesOnce().size == 1 } }
            val note = runBlocking { dao.getNotesOnce().single() }
            assertEquals(runBlocking { dao.getNoteFoldersOnce().single().id }, note.folderId)
            compose.onNodeWithTag("note_menu_${note.id}").performClick()
            compose.onNodeWithText("Pin").performClick()
            compose.waitUntil(5000) { runBlocking { dao.getNotesOnce().single().isPinned } }
            compose.onNodeWithContentDescription("Copy note").performClick()
            assertEquals("Bring notes", (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.getItemAt(0)?.text)
            compose.onNodeWithTag("note_menu_${note.id}").performClick()
            compose.onNodeWithText("Move to folder").performClick()
            compose.onNodeWithText("No folder").performClick()
            compose.waitUntil(5000) { runBlocking { dao.getNotesOnce().single().folderId == null } }
            compose.onNodeWithText("All").performClick()
            compose.onNodeWithTag("note_${note.id}").performClick()
            compose.onNodeWithTag("note_title").performTextReplacement("Updated")
            compose.onNodeWithTag("note_save").performClick()
            compose.waitUntil(5000) { runBlocking { dao.getNotesOnce().single().title == "Updated" } }
            compose.onNodeWithTag("note_menu_${note.id}").performClick()
            compose.onNodeWithText("Delete").performClick()
            compose.onNodeWithText("Delete note?").assertExists()
            compose.onNodeWithText("Delete").performClick()
            compose.waitUntil(5000) { runBlocking { dao.getNotesOnce().isEmpty() } }
        } finally {
            compose.runOnIdle { showScreen = false }
            compose.waitForIdle()
        }
    }

    @Test fun migrationAddsNotesWithoutDeletingExistingData() {
        val name = "notes-migration-${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        fun helper(version: Int) = factory.create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE original (id INTEGER PRIMARY KEY, value TEXT NOT NULL)")
                    db.execSQL("INSERT INTO original VALUES (1, 'saved')")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    assertEquals(13, oldVersion); assertEquals(14, newVersion)
                    BayanDatabase.MIGRATION_13_14.migrate(db)
                }
            }).build())
        try {
            helper(13).use { assertEquals(13, it.writableDatabase.version) }
            helper(14).use { helper ->
                val sql = helper.writableDatabase
                sql.query("SELECT value FROM original").use { assertTrue(it.moveToFirst()); assertEquals("saved", it.getString(0)) }
                sql.execSQL("INSERT INTO note_folders (name) VALUES ('Work')")
                sql.execSQL("INSERT INTO notes (title,content,folderId,isPinned,updatedAt) VALUES ('Title','Body',1,1,42)")
                sql.query("SELECT title,content FROM notes").use { assertTrue(it.moveToFirst()); assertEquals("Title", it.getString(0)); assertEquals("Body", it.getString(1)) }
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun notesAndFoldersSurviveDatabaseReopen() = runBlocking {
        val name = "notes-persistence-${System.nanoTime()}.db"
        try {
            val first = Room.databaseBuilder(context, BayanDatabase::class.java, name).build()
            val folderId = first.bayanDao().insertNoteFolder(NoteFolderEntity(name = "Study"))
            first.bayanDao().insertNote(NoteEntity(title = "Title", content = "Text\nLine two", folderId = folderId, isPinned = true))
            first.close()
            val second = Room.databaseBuilder(context, BayanDatabase::class.java, name).build()
            try {
                val (folders, notes) = second.bayanDao().getNotesSnapshot()
                assertEquals("Study", folders.single().name)
                assertEquals(folderId, notes.single().folderId)
                assertEquals("Text\nLine two", notes.single().content)
                assertTrue(notes.single().isPinned)
            } finally { second.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun roomOpensMigratedVersion13WithoutLosingClipboard() = runBlocking {
        val name = "notes-room-migration-${System.nanoTime()}.db"
        try {
            val original = Room.databaseBuilder(context, BayanDatabase::class.java, name).build()
            original.bayanDao().insertClipboardItem(ClipboardEntity(text = "existing data", isPinned = true))
            original.close()
            android.database.sqlite.SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, 0).use { sql ->
                sql.execSQL("DROP TABLE notes")
                sql.execSQL("DROP TABLE note_folders")
                sql.version = 13
            }
            val upgraded = Room.databaseBuilder(context, BayanDatabase::class.java, name)
                .addMigrations(BayanDatabase.MIGRATION_13_14).build()
            try {
                assertEquals("existing data", upgraded.bayanDao().getPinnedClipboardItems().single().text)
                val folder = upgraded.bayanDao().insertNoteFolder(NoteFolderEntity(name = "Work"))
                upgraded.bayanDao().insertNote(NoteEntity(title = "Hello", content = "Text", folderId = folder))
                assertEquals("Hello", upgraded.bayanDao().getNotesOnce().single().title)
            } finally { upgraded.close() }
        } finally { context.deleteDatabase(name) }
    }
}
