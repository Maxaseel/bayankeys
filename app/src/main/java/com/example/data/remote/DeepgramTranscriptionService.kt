package com.example.data.remote

import android.content.ContentResolver
import android.net.Uri
import okhttp3.MediaType
import okhttp3.Call
import okhttp3.Callback
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okio.BufferedSink
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AudioTranscriptionResult(val transcript: String, val language: String, val wordsJson: String)

interface AudioProvider {
    fun testApiKey(apiKey: String)
    suspend fun transcribe(
        uri: Uri,
        mimeType: String?,
        knownLength: Long?,
        apiKey: String,
        languageCode: String?,
        smartFormatEnabled: Boolean,
        punctuateEnabled: Boolean,
        paragraphsEnabled: Boolean,
        identifySpeakers: Boolean,
        onProgress: (Float?) -> Unit
    ): AudioTranscriptionResult
}

/** Deepgram implementation of the pluggable audio transcription provider contract. */
class DeepgramProvider internal constructor(
    private val resolver: ContentResolver,
    private val baseUrl: String = "https://api.deepgram.com"
) : AudioProvider {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.MINUTES)
        .readTimeout(3, TimeUnit.MINUTES)
        .callTimeout(15, TimeUnit.MINUTES)
        .build()

    override fun testApiKey(apiKey: String) {
        val request = Request.Builder()
            .url("$baseUrl/v1/projects")
            .header("Authorization", "Token ${apiKey.trim()}")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (response.isSuccessful) return
            when (response.code) {
                401, 403 -> throw IOException("Deepgram rejected this API key (HTTP ${response.code}). Check the key and its permissions.")
                else -> throw IOException("Deepgram key test failed (HTTP ${response.code}). Please try again.")
            }
        }
    }

    override suspend fun transcribe(
        uri: Uri,
        mimeType: String?,
        knownLength: Long?,
        apiKey: String,
        languageCode: String?,
        smartFormatEnabled: Boolean,
        punctuateEnabled: Boolean,
        paragraphsEnabled: Boolean,
        identifySpeakers: Boolean,
        onProgress: (Float?) -> Unit
    ): AudioTranscriptionResult {
        val mediaType = mimeType?.toMediaTypeOrNull() ?: "application/octet-stream".toMediaTypeOrNull()
        val body = object : RequestBody() {
            override fun contentType(): MediaType? = mediaType
            override fun contentLength(): Long = knownLength?.takeIf { it >= 0 } ?: -1L
            override fun writeTo(sink: BufferedSink) {
                val input = resolver.openInputStream(uri) ?: throw IOException("Unable to open the selected media file.")
                input.use { stream ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var sent = 0L
                    while (true) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        sink.write(buffer, 0, count)
                        sent += count
                        val total = contentLength()
                        if (total > 0L) onProgress((sent.toFloat() / total).coerceIn(0f, 1f))
                    }
                    onProgress(1f)
                }
            }
        }
        val endpoint = buildString {
            append("$baseUrl/v1/listen?model=nova-3")
            append("&smart_format=").append(smartFormatEnabled)
            append("&punctuate=").append(punctuateEnabled)
            append("&paragraphs=").append(paragraphsEnabled)
            append("&utterances=true")
            if (identifySpeakers) append("&diarize_model=latest")
            if (languageCode.isNullOrBlank()) append("&detect_language=true")
            else append("&language=").append(java.net.URLEncoder.encode(languageCode.trim(), "UTF-8"))
        }
        val request = Request.Builder().url(endpoint)
            .header("Authorization", "Token ${apiKey.trim()}")
            .header("Content-Type", mediaType.toString())
            .post(body).build()
        return suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    continuation.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    val result = runCatching {
                        response.use {
                            val text = it.body?.string().orEmpty()
                            if (!it.isSuccessful) throw IOException(errorMessage(it, text))
                            parseTranscript(text)
                        }
                    }
                    continuation.resumeWith(result)
                }
            })
        }
    }

    private fun parseTranscript(raw: String): AudioTranscriptionResult {
        val root = runCatching { JSONObject(raw) }.getOrElse { throw IOException("Deepgram returned an unreadable response.") }
        val channel = root.optJSONObject("results")?.optJSONArray("channels")?.optJSONObject(0)
        val alternative = channel?.optJSONArray("alternatives")?.optJSONObject(0)
            ?: throw IOException("Deepgram returned no transcript.")
        val words = alternative.optJSONArray("words")
        val paragraphTranscript = alternative.optJSONObject("paragraphs")
            ?.optString("transcript")?.takeUnless { it == "null" }.orEmpty()
        val plainTranscript = alternative.optString("transcript").takeUnless { it == "null" }.orEmpty()
        val wordsTranscript = words?.let { wordArray ->
            (0 until wordArray.length()).mapNotNull { index ->
                wordArray.optJSONObject(index)?.let { word ->
                    word.optString("punctuated_word").takeIf { it.isNotBlank() && it != "null" }
                        ?: word.optString("word").takeIf { it.isNotBlank() && it != "null" }
                }
            }.joinToString(" ")
        }.orEmpty()
        val transcript = paragraphTranscript.ifBlank { plainTranscript.ifBlank { wordsTranscript } }
        if (transcript.isBlank()) throw IOException("Deepgram returned no transcript.")
        val language = sequenceOf(
            alternative.optString("detected_language"),
            channel?.optString("detected_language").orEmpty(),
            channel?.optString("language").orEmpty(),
            root.optString("detected_language")
        ).firstOrNull { it.isNotBlank() && it != "null" }.orEmpty()
        return AudioTranscriptionResult(transcript, language, words?.toString() ?: "[]")
    }

    private fun errorMessage(response: Response, body: String): String {
        if (response.code == 401 || response.code == 403) return "Deepgram rejected this API key (HTTP ${response.code}). Check the key and permissions."
        val message = runCatching {
            val json = JSONObject(body)
            json.optString("err_msg").ifBlank { json.optString("message") }
        }.getOrNull().orEmpty()
        return message.takeIf { it.isNotBlank() }?.let { "Deepgram transcription failed: $it" }
            ?: "Deepgram transcription failed (HTTP ${response.code}). Please try again."
    }
}

/** Backward-compatible service name for callers that only use Deepgram. */
typealias DeepgramTranscriptionService = DeepgramProvider
