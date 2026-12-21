package com.example

import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderType
import com.example.data.model.BuiltinBotAction
import com.example.data.model.TargetTranslateLanguage
import com.example.data.model.TranslationProviderType
import com.example.data.model.writingBotTemplates
import com.example.data.remote.AiTranslationService
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BotProviderTest {
    @Test
    fun groupBotSendsInstructionsAndSourceToConfiguredProvider() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val captured = AtomicReference<String>()
        server.createContext("/v1/chat/completions") { exchange ->
            captured.set(exchange.requestBody.bufferedReader().use { it.readText() })
            val reply = """{"choices":[{"message":{"content":"النص المحسّن"}}]}""".toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, reply.size.toLong())
            exchange.responseBody.use { it.write(reply) }
        }
        server.start()
        try {
            val bot = writingBotTemplates(true).first()
            val config = AiProviderConfig(aiProvider = AiProviderType.CUSTOM, aiCustomBaseUrl = "http://127.0.0.1:${server.address.port}/v1", aiApiKey = "synthetic-test-key", aiModel = "test-model")
            val result = AiTranslationService().runCustomBot("النص الأصلي", bot, config)
            assertEquals("النص المحسّن", result.getOrThrow())
            val request = JSONObject(captured.get())
            assertEquals("test-model", request.getString("model"))
            val messages = request.getJSONArray("messages")
            assertTrue(messages.getJSONObject(0).getString("content").contains(bot.prompt))
            assertTrue(messages.getJSONObject(1).getString("content").contains("النص الأصلي"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun bubbleUsesConfiguredTranslationProviderAndCancelsItsOwnRequest() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val captured = AtomicReference<String>()
        server.createContext("/translate") { exchange ->
            captured.set(exchange.requestBody.bufferedReader().use { it.readText() })
            val reply = """{"translatedText":"Bonjour"}""".toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, reply.size.toLong())
            exchange.responseBody.use { it.write(reply) }
        }
        server.start()
        try {
            val config = AiProviderConfig(
                translationProvider = TranslationProviderType.LIBRE_TRANSLATE,
                translationEndpoint = "http://127.0.0.1:${server.address.port}/translate"
            )
            val service = AiTranslationService()
            val aborted = service.newWritingToolRequest().apply { cancel() }
            val cancelled = runCatching {
                aborted.run("do not send", BuiltinBotAction.TRANSLATE, TargetTranslateLanguage.FRENCH, config)
            }
            assertFalse(cancelled.isSuccess)
            assertEquals(null, captured.get())

            val response = service.newWritingToolRequest()
                .run("مرحبا", BuiltinBotAction.TRANSLATE, TargetTranslateLanguage.FRENCH, config)
            assertEquals("Bonjour", response)
            val request = JSONObject(captured.get())
            assertEquals("مرحبا", request.getString("q"))
            assertEquals("fr", request.getString("target"))
        } finally {
            server.stop(0)
        }
    }
}
