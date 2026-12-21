package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BayanDatabase
import com.example.data.local.SettingsRepository
import com.example.data.model.BackupSection
import com.example.data.model.KeyboardFontStyle
import com.example.data.repository.BayanRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONArray
import org.json.JSONObject
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ImportedFontsTest {
    private lateinit var context: Context
    private lateinit var settings: SettingsRepository
    private lateinit var database: BayanDatabase
    private lateinit var repository: BayanRepository

    @Before fun setup() {
        context = ApplicationProvider.getApplicationContext()
        settings = SettingsRepository(context)
        runBlocking { settings.importSettingsJson(JSONArray(), JSONObject(), fontData = JSONArray()) }
        database = Room.inMemoryDatabaseBuilder(context, BayanDatabase::class.java).allowMainThreadQueries().build()
        repository = BayanRepository(database.bayanDao(), settings)
    }
    @After fun close() {
        runBlocking { settings.importSettingsJson(JSONArray(), JSONObject(), fontData = JSONArray()) }
        database.close()
    }

    private fun sourceFont(name: String, original: String = "cairo.ttf"): File {
        val font = File("src/main/res/font/$original")
        check(font.isFile)
        return File(context.cacheDir, name).apply { writeBytes(font.readBytes()) }
    }

    @Test fun importedFontsSurviveBackupOnAnotherDeviceAndRestoreProfilesAndThemes() = runBlocking {
        val source1 = sourceFont("first.ttf")
        val source2 = sourceFont("second.otf", "ibm_plex_sans_arabic.ttf")
        val first = settings.importFont(Uri.fromFile(source1))
        val second = settings.importFont(Uri.fromFile(source2))
        assertTrue(source1.delete())
        assertTrue(source2.delete())

        settings.selectImportedFont(first.id)
        val before = settings.themeConfigFlow.first()
        val firstFile = File(before.customFontPath!!)
        assertTrue(firstFile.isFile)
        assertEquals(KeyboardFontStyle.CUSTOM, before.fontStyle)
        settings.saveKeyboardProfile("Custom font profile")
        settings.saveUserKeyboardTheme("Custom font theme", before)
        settings.selectImportedFont(second.id)
        val backup = repository.exportBackup("font-test-password")
        assertTrue(firstFile.delete())
        assertTrue(File(settings.themeConfigFlow.first().customFontPath!!).delete())

        repository.importBackup(backup, "font-test-password", setOf(BackupSection.THEMES)).getOrThrow()

        val restored = settings.importedFontsFlow.first()
        val restoredFirst = restored.single { it.name == "first.ttf" }
        val restoredSecond = restored.single { it.name == "second.otf" }
        assertNotEquals(first.id, restoredFirst.id)
        assertNotEquals(second.id, restoredSecond.id)
        assertArrayEquals(File("src/main/res/font/ibm_plex_sans_arabic.ttf").readBytes(),
            File(settings.themeConfigFlow.first().customFontPath!!).readBytes())
        assertEquals(restoredSecond.id, settings.themeConfigFlow.first().customFontId)
        val restoredTheme = settings.userKeyboardThemesFlow.first().single { it.name == "Custom font theme" }
        assertEquals(restoredFirst.id, restoredTheme.config.customFontId)
        settings.applyUserKeyboardTheme(restoredTheme)
        assertEquals(restoredFirst.id, settings.themeConfigFlow.first().customFontId)
        settings.selectImportedFont(restoredSecond.id)
        settings.applyKeyboardProfile("Custom font profile")
        assertEquals(restoredFirst.id, settings.themeConfigFlow.first().customFontId)
        assertTrue(File(settings.themeConfigFlow.first().customFontPath!!).isFile)
    }

    @Test fun importsAndBacksUpAFontLargerThanFourMegabytes() = runBlocking {
        val source = sourceFont("large.ttf")
        source.appendBytes(ByteArray(5 * 1024 * 1024))
        val font = settings.importFont(Uri.fromFile(source))
        val original = File(settings.themeConfigFlow.first().customFontPath!!).readBytes()
        val backup = repository.exportBackup("font-test-password")
        assertTrue(File(settings.themeConfigFlow.first().customFontPath!!).delete())
        source.delete()
        repository.importBackup(backup, "font-test-password", setOf(BackupSection.THEMES)).getOrThrow()
        val restored = settings.importedFontsFlow.first().single { it.name == font.name }
        assertEquals(restored.id, settings.themeConfigFlow.first().customFontId)
        assertArrayEquals(original, File(settings.themeConfigFlow.first().customFontPath!!).readBytes())
    }

    @Test fun rejectsInvalidFontWithoutChangingSelectionOrDeletingSource() = runBlocking {
        val source = File(context.cacheDir, "not-a-font.ttf").apply { writeText("This is not a font") }
        val before = settings.themeConfigFlow.first()
        val beforeList = settings.importedFontsFlow.first()
        assertTrue(runCatching { settings.importFont(Uri.fromFile(source)) }.isFailure)
        assertTrue(source.isFile)
        assertEquals(before, settings.themeConfigFlow.first())
        assertEquals(beforeList, settings.importedFontsFlow.first())
    }

    @Test fun importingStillWorksIfAnOldLocalFontFileIsMissing() = runBlocking {
        val first = settings.importFont(Uri.fromFile(sourceFont("missing.ttf")))
        val firstPath = settings.themeConfigFlow.first().customFontPath!!
        assertTrue(File(firstPath).delete())
        val next = settings.importFont(Uri.fromFile(sourceFont("replacement.ttf")))
        assertEquals(next.id, settings.themeConfigFlow.first().customFontId)
        assertFalse(settings.importedFontsFlow.first().any { it.id == first.id })
        assertTrue(File(settings.themeConfigFlow.first().customFontPath!!).isFile)
    }

    @Test fun selectiveRestoreWithoutThemesLeavesImportedFontsUntouched() = runBlocking {
        val source = sourceFont("selected.ttf")
        val font = settings.importFont(Uri.fromFile(source))
        val backup = repository.exportBackup("font-test-password")
        settings.setKeyboardFontStyle(KeyboardFontStyle.SYSTEM_SERIF)
        repository.importBackup(backup, "font-test-password", setOf(BackupSection.CLIPBOARD)).getOrThrow()
        assertEquals(KeyboardFontStyle.SYSTEM_SERIF, settings.themeConfigFlow.first().fontStyle)
        assertTrue(settings.importedFontsFlow.first().any { it.id == font.id })
    }

    @Test fun batchImportSkipsIdenticalFilesEvenWithDifferentNames() = runBlocking {
        val first = sourceFont("one.ttf")
        val duplicate = sourceFont("renamed.otf")
        val second = sourceFont("two.ttf", "ibm_plex_sans_arabic.ttf")
        val invalid = File(context.cacheDir, "broken.ttf").apply { writeText("invalid") }
        val result = settings.importFonts(listOf(first, duplicate, second, invalid).map(Uri::fromFile))
        assertEquals(2, result.added)
        assertEquals(1, result.duplicates)
        assertEquals(1, result.failed)
        val fonts = settings.importedFontsFlow.first()
        assertEquals(2, fonts.size)
        val chosen = settings.themeConfigFlow.first()
        assertEquals(fonts.last().id, chosen.customFontId)
        val repeated = settings.importFonts(listOf(Uri.fromFile(duplicate)))
        assertEquals(1, repeated.duplicates)
        assertEquals(chosen.customFontId, settings.themeConfigFlow.first().customFontId)
        assertTrue(first.exists() && duplicate.exists() && second.exists())
    }

    @Test fun simultaneousImportsOfSameFontDoNotCreateDuplicates() = runBlocking {
        val a = sourceFont("parallel-one.ttf")
        val b = sourceFont("parallel-two.ttf")
        val first = async(Dispatchers.IO) { settings.importFont(Uri.fromFile(a)) }
        val second = async(Dispatchers.IO) { settings.importFont(Uri.fromFile(b)) }
        assertEquals(first.await().id, second.await().id)
        assertEquals(1, settings.importedFontsFlow.first().size)
    }

    @Test fun deletingFontsCleansSelectionThemesProfilesAndBackups() = runBlocking {
        val first = settings.importFont(Uri.fromFile(sourceFont("remove.ttf")))
        val removedFile = File(settings.themeConfigFlow.first().customFontPath!!)
        settings.saveKeyboardProfile("Uses removed font")
        settings.saveUserKeyboardTheme("Uses removed font", settings.themeConfigFlow.first())
        val second = settings.importFont(Uri.fromFile(sourceFont("keep.ttf", "ibm_plex_sans_arabic.ttf")))
        settings.deleteImportedFont(first.id)
        assertFalse(removedFile.exists())
        assertEquals(listOf(second.id), settings.importedFontsFlow.first().map { it.id })
        assertEquals(second.id, settings.themeConfigFlow.first().customFontId)
        val savedTheme = settings.userKeyboardThemesFlow.first().single { it.name == "Uses removed font" }
        assertNull(savedTheme.config.customFontId)
        assertEquals(KeyboardFontStyle.CAIRO, savedTheme.config.fontStyle)
        settings.applyKeyboardProfile("Uses removed font")
        assertEquals(KeyboardFontStyle.CAIRO, settings.themeConfigFlow.first().fontStyle)
        assertNull(settings.themeConfigFlow.first().customFontId)
        settings.selectImportedFont(second.id)
        val backup = repository.exportBackup("font-test-password")
        repository.importBackup(backup, "font-test-password", setOf(BackupSection.THEMES)).getOrThrow()
        val restored = settings.importedFontsFlow.first().single()
        assertEquals("keep.ttf", restored.name)
        settings.deleteImportedFont(restored.id)
        assertTrue(settings.importedFontsFlow.first().isEmpty())
        assertEquals(KeyboardFontStyle.CAIRO, settings.themeConfigFlow.first().fontStyle)
        assertNull(settings.themeConfigFlow.first().customFontId)
    }
}
