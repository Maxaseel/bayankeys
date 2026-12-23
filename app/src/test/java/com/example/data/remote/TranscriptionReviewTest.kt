package com.example.data.remote

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.example.data.local.BayanDatabase
import com.example.data.local.TranscriptionHistoryEntity
import com.example.ui.TranscriptionFileStatus
import com.example.ui.TranscriptionInputFile
import com.example.ui.TranscriptionPhase
import com.example.ui.eligibleTranscriptionFiles
import com.example.ui.screens.filterTranscriptionHistory
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TranscriptionReviewTest {
    private val words = """[
        {"punctuated_word":"مرحباً.","start":0.25,"end":1.1,"speaker":0},
        {"punctuated_word":"أهلاً","start":2.0,"end":2.5,"speaker":1},
        {"punctuated_word":"بك","start":2.5,"end":3.0,"speaker":1}
    ]"""

    @Test fun editedCaptionPersistsWithTimingAndOtherHistoryFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, BayanDatabase::class.java).build()
        try {
            val dao = db.bayanDao()
            val id = dao.upsertTranscription(TranscriptionHistoryEntity(
                originalName = "meeting.wav", language = "ar", transcript = "مرحباً.\nأهلاً بك",
                wordsJson = words, durationMs = 3800, favorite = true,
                cueTimingEdits = """{"limit":7,"times":{"0":[400,1400]}}"""
            ))
            val before = dao.getTranscriptionById(id)!!
            val (text, edits) = editTranscriptCue(before.wordsJson, 7, before.transcript, before.durationMs,
                before.cueTimingEdits, 0, "أهلاً وسهلاً.")!!
            dao.updateTranscriptCue(id, text, edits)
            val restored = dao.getTranscriptionById(id)!!
            assertTrue(restored.favorite)
            assertEquals("أهلاً وسهلاً.\nأهلاً بك", restored.transcript)
            val cues = reviewTranscriptCues(restored.wordsJson, 7, restored.transcript, restored.durationMs, restored.cueTimingEdits)
            assertEquals(400L, cues[0].startMs)
            assertEquals(1400L, cues[0].endMs)
            assertEquals("أهلاً وسهلاً.", cues[0].text)
            assertEquals(2000L, cues[1].startMs)
            assertTrue(exportTranscriptCues(cues).contains("00:00:00,400 --> 00:00:01,400\nأهلاً وسهلاً."))
        } finally { db.close() }
    }

    @Test fun providerPreservesSpeakerAndRealWordTimingAndExportUsesEdits() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audio = File.createTempFile("review-audio", ".wav", context.cacheDir).apply { writeText("synthetic audio input") }
        val query = AtomicReference<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/v1/listen") { request ->
            query.set(request.requestURI.query)
            request.requestBody.use { it.readBytes() }
            val result = """{"results":{"channels":[{"alternatives":[{"transcript":"مرحباً. أهلاً بك","words":$words}]}]}}"""
                .toByteArray(Charsets.UTF_8)
            request.sendResponseHeaders(200, result.size.toLong())
            request.responseBody.use { it.write(result) }
        }
        server.start()
        try {
            val provider = DeepgramProvider(context.contentResolver, "http://127.0.0.1:${server.address.port}")
            val result = provider.transcribe(Uri.fromFile(audio), "audio/wav", audio.length(), "local-test", "ar", true, true, true, true) { }
            assertTrue(query.get().contains("diarize_model=latest"))
            assertTrue(query.get().contains("language=ar"))
            assertFalse(query.get().contains("detect_language"))
            assertTrue(query.get().contains("smart_format=true"))
            assertTrue(query.get().contains("punctuate=true"))
            assertTrue(query.get().contains("paragraphs=true"))
            val cues = buildTranscriptCues(result.wordsJson, 7, result.transcript, 3800)
            assertEquals(listOf(0, 1), cues.map { it.speaker })
            assertEquals(listOf(250L, 2000L), cues.map { it.startMs })
            val updated = updateCueTiming(cues, 0, parseTranscriptTime("٠٠:٠٠:٠٠،٤٠٠")!!, 1400, 3800)!!
            assertEquals(-1, activeTranscriptCue(updated, 1500))
            assertEquals(0, activeTranscriptCue(updated, 430))
            assertTrue(exportTranscriptCues(updated).contains("00:00:00,400 --> 00:00:01,400"))
            assertNull(updateCueTiming(cues, 1, 900, 2000, 3800))
            assertNull(updateCueTiming(cues, 1, 2100, 4200, 3800))
            provider.transcribe(Uri.fromFile(audio), "audio/wav", audio.length(), "local-test", null, false, false, false, false) { }
            assertTrue(query.get().contains("detect_language=true"))
            assertTrue(query.get().contains("smart_format=false"))
            assertTrue(query.get().contains("punctuate=false"))
            assertTrue(query.get().contains("paragraphs=false"))
            assertFalse(query.get().contains("&language="))
        } finally {
            server.stop(0)
            audio.delete()
        }
    }

    @Test fun pausedNetworkRequestIsCancellableWithoutWaitingForProviderTimeout() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audio = File.createTempFile("cancellation-audio", ".wav", context.cacheDir).apply { writeText("synthetic") }
        val uploading = CompletableDeferred<Unit>()
        val releaseServer = CountDownLatch(1)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/v1/listen") { request ->
            request.requestBody.use { it.readBytes() }
            uploading.complete(Unit)
            releaseServer.await(10, TimeUnit.SECONDS)
            request.close()
        }
        server.start()
        try {
            val provider = DeepgramProvider(context.contentResolver, "http://127.0.0.1:${server.address.port}")
            withTimeout(5_000) {
                val request = async {
                    provider.transcribe(Uri.fromFile(audio), "audio/wav", audio.length(), "local-test", "ar", true, true, true, false) { }
                }
                uploading.await()
                request.cancelAndJoin()
                assertTrue(request.isCancelled)
            }
        } finally {
            releaseServer.countDown()
            server.stop(0)
            audio.delete()
        }
    }

    @Test fun retryTargetsOnlyUnfinishedFilesAndHistoryFiltersByContent() {
        val states = TranscriptionPhase.entries.map {
            TranscriptionFileStatus(TranscriptionInputFile(Uri.parse("file:///${it.name}.wav"), it.name, 0, null), it)
        }
        assertEquals(listOf(TranscriptionPhase.FAILED, TranscriptionPhase.CANCELLED),
            eligibleTranscriptionFiles(states, retry = true).map { it.phase })
        assertEquals(listOf(TranscriptionPhase.READY), eligibleTranscriptionFiles(states, retry = false).map { it.phase })

        val rows = listOf(
            TranscriptionHistoryEntity(1, "meeting.m4a", 1, "ar", "مراجعة الدرس", "[]", favorite = true),
            TranscriptionHistoryEntity(2, "الدرس.wav", 2, "ar", "تجربة", "[]")
        )
        assertEquals(listOf(2L, 1L), filterTranscriptionHistory(rows, "الدرس", 0, false).map { it.id })
        assertEquals(listOf(1L), filterTranscriptionHistory(rows, "الدرس", 0, true).map { it.id })
    }

    @Test fun migrationPreservesExistingTranscriptAndDefaultsForReviewFields() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "transcription-migration-${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        fun helper(version: Int) = factory.create(SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE transcription_history (id INTEGER PRIMARY KEY, transcript TEXT NOT NULL)")
                    db.execSQL("INSERT INTO transcription_history VALUES (1, 'Saved before update')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    assertEquals(12, oldVersion)
                    assertEquals(13, newVersion)
                    BayanDatabase.MIGRATION_12_13.migrate(db)
                }
            }).build())
        try {
            helper(12).use { assertEquals(12, it.writableDatabase.version) }
            helper(13).use { helper ->
                helper.writableDatabase.query("SELECT transcript, favorite, mediaUri, durationMs, speakerNames, cueTimingEdits FROM transcription_history").use {
                    assertTrue(it.moveToFirst())
                    assertEquals("Saved before update", it.getString(0))
                    assertEquals(0, it.getInt(1))
                    assertTrue(it.isNull(2))
                    assertTrue(it.isNull(3))
                    assertEquals("{}", it.getString(4))
                    assertEquals("{}", it.getString(5))
                }
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
