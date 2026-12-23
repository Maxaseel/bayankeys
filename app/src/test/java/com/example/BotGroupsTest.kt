package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BayanDatabase
import com.example.data.local.SettingsRepository
import com.example.data.model.BotIconOption
import com.example.data.model.CustomBotItem
import com.example.data.model.visibleKeyboardBots
import com.example.data.repository.BayanRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BotGroupsTest {
    private lateinit var context: Context
    private lateinit var db: BayanDatabase
    private lateinit var repository: BayanRepository
    private val databaseName = "bot-groups-test.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        openDatabase()
    }

    private fun openDatabase() {
        db = Room.databaseBuilder(context, BayanDatabase::class.java, databaseName)
            .addMigrations(BayanDatabase.MIGRATION_10_11, BayanDatabase.MIGRATION_11_12, BayanDatabase.MIGRATION_12_13, BayanDatabase.MIGRATION_13_14).build()
        repository = BayanRepository(db.bayanDao(), SettingsRepository(context))
    }

    private fun rewindTranscriptionSchema(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        listOf("mediaUri", "durationMs", "favorite", "speakerNames", "cueTimingEdits").forEach { column ->
            db.execSQL("ALTER TABLE transcription_history DROP COLUMN $column")
        }
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun groupsAndMembershipSurviveEditsAndDatabaseReopen() = runBlocking {
        val group = repository.saveBotGroup(name = "العمل")
        val otherGroup = repository.saveBotGroup(name = "الشخصي")
        val bot = repository.saveCustomBot(name = "مساعد", prompt = "تعليمات", iconOption = BotIconOption.BOT_CHAT)
        repository.setCustomBotGroup(bot, group)
        repository.saveCustomBot(id = bot, name = "مساعد معدل", prompt = "جديد", iconOption = BotIconOption.BOT_CHAT)
        repository.toggleBotPinnedToToolbar(CustomBotItem(id = bot, name = "مساعد معدل", prompt = "جديد"))

        assertEquals(group, db.bayanDao().getCustomBotById(bot)?.groupId)
        assertFalse(db.bayanDao().getCustomBotById(bot)!!.isPinnedToToolbar)
        db.close()
        openDatabase()
        assertEquals(setOf(group, otherGroup), db.bayanDao().observeBotGroups().first().map { it.id }.toSet())
        assertEquals(group, db.bayanDao().getCustomBotById(bot)?.groupId)
        assertEquals("مساعد معدل", db.bayanDao().getCustomBotById(bot)?.name)

        repository.setCustomBotGroup(bot, otherGroup)
        assertEquals(otherGroup, db.bayanDao().getCustomBotById(bot)?.groupId)
        repository.deleteBotGroup(otherGroup)
        assertNull(db.bayanDao().getCustomBotById(bot)?.groupId)
        assertTrue(db.bayanDao().observeBotGroups().first().none { it.id == otherGroup })
        db.close()
        openDatabase()
        assertNull(db.bayanDao().getCustomBotById(bot)?.groupId)
        assertEquals("مساعد معدل", db.bayanDao().getCustomBotById(bot)?.name)
    }

    @Test
    fun assigningMissingGroupDoesNotChangeMembership() = runBlocking {
        val group = repository.saveBotGroup(name = "العمل")
        val bot = repository.saveCustomBot(name = "مساعد", prompt = "تعليمات", iconOption = BotIconOption.BOT_CHAT)
        repository.setCustomBotGroup(bot, group)
        try {
            repository.setCustomBotGroup(bot, group + 1000)
            fail("A missing group must not be assigned")
        } catch (_: IllegalArgumentException) {
            assertEquals(group, db.bayanDao().getCustomBotById(bot)?.groupId)
        }
        repository.setCustomBotGroup(bot, null)
        assertNull(db.bayanDao().getCustomBotById(bot)?.groupId)
    }

    @Test
    fun visibilityAndOrderSurviveReopenAndEdits() = runBlocking {
        val group = repository.saveBotGroup(name = "كتابة")
        val first = repository.saveCustomBot(name = "أول", prompt = "1", iconOption = BotIconOption.BOT_CHAT, groupId = group)
        val second = repository.saveCustomBot(name = "ثان", prompt = "2", iconOption = BotIconOption.BOT_CHAT, groupId = group)
        repository.reorderGroupBots(group, listOf(second, first))
        repository.toggleBotVisibility(first)
        repository.toggleGroupVisibility(group)
        repository.saveCustomBot(id = first, name = "معدل", prompt = "1", iconOption = BotIconOption.BOT_CHAT)
        db.close()
        openDatabase()
        assertFalse(db.bayanDao().getBotGroupById(group)!!.isVisible)
        assertFalse(db.bayanDao().getCustomBotById(first)!!.isVisible)
        assertEquals(1, db.bayanDao().getCustomBotById(first)!!.sortOrder)
        assertEquals(0, db.bayanDao().getCustomBotById(second)!!.sortOrder)
        assertTrue(visibleKeyboardBots(repository.customBots.first(), repository.botGroups.first()).isEmpty())
        repository.toggleGroupVisibility(group)
        assertEquals(listOf(second), visibleKeyboardBots(repository.customBots.first(), repository.botGroups.first()).map { it.id })
    }

    @Test
    fun migrationPreservesExistingGroupsAndBots() = runBlocking {
        val group = repository.saveBotGroup(name = "قديمة")
        val bot = repository.saveCustomBot(name = "موجود", prompt = "تعليمات", iconOption = BotIconOption.BOT_CHAT, groupId = group)
        val sqlite = db.openHelper.writableDatabase
        sqlite.execSQL("ALTER TABLE custom_bots DROP COLUMN isVisible")
        sqlite.execSQL("ALTER TABLE custom_bots DROP COLUMN sortOrder")
        sqlite.execSQL("ALTER TABLE bot_groups DROP COLUMN isVisible")
        sqlite.execSQL("ALTER TABLE clipboard_items DROP COLUMN shortcut")
        rewindTranscriptionSchema(sqlite)
        sqlite.version = 10
        db.close()
        openDatabase()
        assertEquals("قديمة", db.bayanDao().getBotGroupById(group)?.name)
        assertTrue(db.bayanDao().getBotGroupById(group)!!.isVisible)
        assertEquals(group, db.bayanDao().getCustomBotById(bot)?.groupId)
        assertTrue(db.bayanDao().getCustomBotById(bot)!!.isVisible)
        assertEquals(0, db.bayanDao().getCustomBotById(bot)!!.sortOrder)
    }

    @Test
    fun clipboardMigrationKeepsPinnedEntries() = runBlocking {
        repository.addManualClip("محفوظ", true)
        val sqlite = db.openHelper.writableDatabase
        sqlite.execSQL("ALTER TABLE clipboard_items DROP COLUMN shortcut")
        rewindTranscriptionSchema(sqlite)
        sqlite.version = 11
        db.close()
        openDatabase()
        val restored = db.bayanDao().getPinnedClipboardItems().single()
        assertEquals("محفوظ", restored.text)
        assertEquals("", restored.shortcut)
    }

    @Test
    fun writingGroupCreatesEditableAndRunnableBots() = runBlocking {
        val group = repository.createWritingBotGroup(true)
        val members = db.bayanDao().observeCustomBots().first().filter { it.groupId == group }.sortedBy { it.sortOrder }
        assertEquals(listOf("إعادة صياغة", "تقصير", "التوسع", "التحقق من القواعد النحوية", "تغيير النغمة", "ملخص"), members.map { it.name })
        assertTrue(members.all { it.prompt.isNotBlank() && !it.isPinnedToToolbar })
        repository.saveCustomBot(id = members.first().id, name = "صياغة جديدة", prompt = "تعليمات مخصصة", iconOption = BotIconOption.CONTENT_CREATOR)
        assertEquals(group, db.bayanDao().getCustomBotById(members.first().id)?.groupId)
    }
}
