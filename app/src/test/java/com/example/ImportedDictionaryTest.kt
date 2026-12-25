package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.dictionary.AospDictionaryReader
import com.example.data.dictionary.ImportedDictionaryStore
import com.example.data.local.BayanDatabase
import com.example.data.local.SettingsRepository
import com.example.data.model.KeyboardLanguage
import com.example.data.model.BackupSection
import com.example.data.repository.BayanRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ImportedDictionaryTest {
    private fun fixture(): ByteArray = javaClass.classLoader!!.getResourceAsStream("dictionaries/synthetic-en.dict")!!.use { it.readBytes() }

    @Test fun readsAospBinaryAndRejectsMalformedInput() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "synthetic-dictionary.dict")
        file.writeBytes(fixture())
        val reader = AospDictionaryReader(file)
        assertEquals("en-US", reader.header.locale)
        val words = mutableListOf<Pair<String, Int>>()
        reader.readWords { word, frequency -> words.add(word to frequency) }
        assertEquals(mapOf("hello" to 200, "help" to 190, "world" to 180, "badword" to 20), words.toMap())
        file.writeBytes(fixture().copyOf(40))
        assertThrows(IllegalArgumentException::class.java) { AospDictionaryReader(file) }
    }

    @Test fun importProvidesSuggestionsAndDeletionPreservesLearnedWords() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BayanDatabase::class.java).allowMainThreadQueries().build()
        val store = ImportedDictionaryStore(context)
        val repository = BayanRepository(db.bayanDao(), SettingsRepository(context), importedDictionaries = store)
        val file = File(context.cacheDir, "synthetic-dictionary.dict").apply { writeBytes(fixture()) }
        var importedId: String? = null
        try {
            val imported = repository.importDictionary(Uri.fromFile(file), KeyboardLanguage.ENGLISH)
            importedId = imported.id
            assertEquals("en-US", imported.locale)
            assertEquals(4, imported.wordCount)
            repository.addCustomWord("hero", KeyboardLanguage.ENGLISH)
            val suggestions = repository.getSuggestions("he", null, KeyboardLanguage.ENGLISH, listOf(KeyboardLanguage.ENGLISH), false)
            assertTrue(suggestions.any { it.text == "hello" && !it.isLearned })
            assertEquals("hello", repository.glideCandidates("helo", KeyboardLanguage.ENGLISH).first())
            assertTrue(repository.glideCandidates("helo", KeyboardLanguage.ARABIC).isEmpty())
            assertTrue(suggestions.any { it.text == "help" && !it.isLearned })
            assertTrue(suggestions.any { it.text == "hero" && it.isLearned })
            assertTrue(ImportedDictionaryStore(context).dictionaries.value.any { it.id == imported.id })
            val backup = repository.exportBackup("a-test-backup-password")
            assertFalse(backup.contains("hello"))
            repository.deleteDictionary(imported.id)
            assertFalse(repository.getSuggestions("he", null, KeyboardLanguage.ENGLISH, listOf(KeyboardLanguage.ENGLISH), false).any { it.text == "hello" })
            assertNotNull(db.bayanDao().getWord("hero", "en"))
            repository.importBackup(backup, "a-test-backup-password", setOf(BackupSection.DICTIONARY)).getOrThrow()
            assertTrue(repository.getSuggestions("he", null, KeyboardLanguage.ENGLISH, listOf(KeyboardLanguage.ENGLISH), false).any { it.text == "hello" })
            repository.importBackup(backup, "a-test-backup-password", setOf(BackupSection.DICTIONARY)).getOrThrow()
            assertEquals(1, store.dictionaries.value.count { it.id == imported.id })
            val before = store.dictionaries.value
            file.writeBytes(byteArrayOf(1, 2, 3))
            assertTrue(runCatching { repository.importDictionary(Uri.fromFile(file), KeyboardLanguage.ENGLISH) }.isFailure)
            assertEquals(before, store.dictionaries.value)
        } finally { importedId?.let { repository.deleteDictionary(it) }; db.close() }
    }
}
