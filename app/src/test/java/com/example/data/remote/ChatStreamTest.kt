package com.example.data.remote

import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderType
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChatStreamTest {
    @Test fun separateStreamsKeepAllChunksWithASlowConsumer() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val thinking = List(100) { "idea-$it " }
        val answer = List(100) { "word-$it " }
        val body = buildString {
            for (index in thinking.indices) {
                appendLine("""data: {"choices":[{"delta":{"reasoning_content":"${thinking[index]}","content":"${answer[index]}"}}]}""")
                appendLine()
            }
            appendLine("""data: {"choices":[{"delta":{},"finish_reason":"length"}]}""")
            appendLine()
            appendLine("data: [DONE]")
        }.toByteArray()
        server.createContext("/") { exchange ->
            exchange.requestBody.use { it.readBytes() }
            exchange.responseHeaders.add("Content-Type", "text/event-stream")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val config = AiProviderConfig(
                aiProvider = AiProviderType.CUSTOM,
                aiCustomBaseUrl = "http://127.0.0.1:${server.address.port}/v1",
                aiModel = "test-model",
                aiApiKey = "synthetic-test-key"
            )
            val chunks = AiTranslationService().chatStream("test", emptyList(), config)
                .onEach { delay(2) }.toList()
            assertEquals(thinking, chunks.filterIsInstance<ChatStreamEvent.Reasoning>().map { it.text })
            assertEquals(answer, chunks.filterIsInstance<ChatStreamEvent.Answer>().map { it.text })
            assertEquals(ChatStreamEvent.LengthLimit, chunks.last())
        } finally {
            server.stop(0)
        }
    }
}
