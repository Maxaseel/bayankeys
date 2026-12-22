package com.example.ocr

import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetSocketAddress
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OcrModelsTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun pausesResumesAndDeletesVerifiedModel() = runBlocking {
        val payload = ByteArray(160_000) { (it % 241).toByte() }
        val digest = MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it) }
        val model = OcrModel(OcrLanguage.ARABIC, OcrQuality.FAST, payload.size.toLong(), digest)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val executor = Executors.newCachedThreadPool()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply { this.executor = executor }
        val firstChunk = CountDownLatch(1)
        val release = CountDownLatch(1)
        val cancelChunk = CountDownLatch(1)
        val cancelRelease = CountDownLatch(1)
        val wholeRequests = AtomicInteger()
        val requests = java.util.concurrent.LinkedBlockingQueue<String>()
        server.createContext("/") { exchange ->
            val range = exchange.requestHeaders.getFirst("Range")
            requests.add(range ?: "whole")
            val offset = range?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0
            if (offset > 0) exchange.responseHeaders.add("Content-Range", "bytes $offset-${payload.lastIndex}/${payload.size}")
            try {
                exchange.sendResponseHeaders(if (offset > 0) 206 else 200, (payload.size - offset).toLong())
                exchange.responseBody.use { output ->
                    if (offset == 0) {
                        val firstRequest = wholeRequests.incrementAndGet() == 1
                        output.write(payload, 0, 65536)
                        output.flush()
                        (if (firstRequest) firstChunk else cancelChunk).countDown()
                        (if (firstRequest) release else cancelRelease).await(10, TimeUnit.SECONDS)
                        output.write(payload, 65536, payload.size - 65536)
                    } else output.write(payload, offset, payload.size - offset)
                }
            } catch (_: IOException) {
                // Client intentionally pauses and closes the first response.
            } finally {
                exchange.close()
            }
        }
        server.start()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().url("http://127.0.0.1:${server.address.port}/").build())
        }.build()
        val store = OcrModels(folder.root, scope, client)
        suspend fun phase(expected: OcrDownloadPhase) = withTimeout(15_000) {
            store.downloads.first { it[model]?.phase == expected }.getValue(model)
        }
        try {
            store.download(model)
            assertTrue(firstChunk.await(8, TimeUnit.SECONDS))
            withTimeout(8000) { store.downloads.first { (it[model]?.bytes ?: 0) > 0 } }
            store.pause(model)
            val saved = phase(OcrDownloadPhase.PAUSED).bytes
            release.countDown()
            assertTrue(saved in 1 until model.size)
            assertNull(store.modelDirectory(model))
            store.download(model)
            phase(OcrDownloadPhase.READY)
            assertEquals(listOf("whole", "bytes=$saved-"), requests.toList())
            val installed = checkNotNull(store.modelDirectory(model)).resolve("tessdata/ara.traineddata")
            assertArrayEquals(payload, installed.readBytes())
            store.discard(model)
            phase(OcrDownloadPhase.AVAILABLE)
            assertNull(store.modelDirectory(model))
            store.download(model)
            assertTrue(cancelChunk.await(8, TimeUnit.SECONDS))
            withTimeout(8000) { store.downloads.first { (it[model]?.bytes ?: 0) > 0 } }
            store.discard(model)
            phase(OcrDownloadPhase.AVAILABLE)
            assertFalse(installed.parentFile.parentFile.resolve("download.part").exists())
            assertNull(store.modelDirectory(model))
        } finally {
            release.countDown()
            cancelRelease.countDown()
            scope.cancel()
            server.stop(0)
            executor.shutdownNow()
            client.dispatcher.executorService.shutdownNow()
            client.connectionPool.evictAll()
        }
    }

    @Test fun rejectsModelWithCorrectSizeButWrongContents() = runBlocking {
        val payload = byteArrayOf(4, 3, 2, 1)
        val model = OcrModel(OcrLanguage.ARABIC, OcrQuality.FAST, payload.size.toLong(), "0".repeat(64))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            okhttp3.Response.Builder().request(chain.request()).protocol(okhttp3.Protocol.HTTP_1_1)
                .code(200).message("OK").body(okhttp3.ResponseBody.create(null, payload)).build()
        }.build()
        try {
            val store = OcrModels(folder.root, scope, client)
            store.download(model)
            val failed = withTimeout(8000) {
                store.downloads.first { it[model]?.phase == OcrDownloadPhase.FAILED }.getValue(model)
            }
            assertEquals(0L, failed.bytes)
            assertNull(store.modelDirectory(model))
        } finally {
            scope.cancel()
        }
    }

    @Test fun fullResponseToRangeRequestReplacesPartialInsteadOfAppending() {
        assertFalse(resumeResponse(200, null, 30, 100))
        assertTrue(resumeResponse(206, "bytes 30-99/100", 30, 100))
        assertThrows(IOException::class.java) { resumeResponse(206, "bytes 40-99/100", 30, 100) }
        assertThrows(IOException::class.java) { resumeResponse(416, null, 30, 100) }
    }
}
