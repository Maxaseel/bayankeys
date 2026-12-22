package com.example.ocr

import android.content.Context
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request

internal enum class OcrDownloadPhase { AVAILABLE, DOWNLOADING, STOPPING, PAUSED, READY, FAILED }
internal data class OcrDownload(val phase: OcrDownloadPhase, val bytes: Long = 0)

internal class OcrModels(
    private val directory: File,
    private val scope: CoroutineScope,
    private val client: OkHttpClient = OkHttpClient()
) {
    private enum class Stop { PAUSE, DISCARD }
    private class Transfer(val call: Call, var stop: Stop? = null)
    private val lock = Any()
    private val transfers = mutableMapOf<OcrModel, Transfer>()
    private val updates = MutableStateFlow(OcrCatalog.models.associateWith(::onDisk))
    val downloads = updates.asStateFlow()

    fun modelDirectory(model: OcrModel): File? =
        modelRoot(model).takeIf { modelFile(model).length() == model.size }

    private fun modelRoot(model: OcrModel) = File(directory, "${model.language.code}-${model.sha256.take(16)}")
    private fun modelFile(model: OcrModel) = File(modelRoot(model), "tessdata/${model.language.code}.traineddata")
    private fun partialFile(model: OcrModel) = File(modelRoot(model), "download.part")

    private fun onDisk(model: OcrModel): OcrDownload {
        if (modelDirectory(model) != null) return OcrDownload(OcrDownloadPhase.READY, model.size)
        val bytes = partialFile(model).length()
        return if (bytes > 0L) OcrDownload(OcrDownloadPhase.PAUSED, bytes.coerceAtMost(model.size))
            else OcrDownload(OcrDownloadPhase.AVAILABLE)
    }

    private fun set(model: OcrModel, phase: OcrDownloadPhase, bytes: Long = 0) {
        updates.value = updates.value + (model to OcrDownload(phase, bytes))
    }

    fun download(model: OcrModel): Unit = synchronized(lock) {
        if (model in transfers || modelDirectory(model) != null) return
        val partial = partialFile(model)
        val offset = partial.length().takeIf { it in 1 until model.size } ?: 0L
        val request = Request.Builder().url(model.url).header("Accept-Encoding", "identity").apply {
            if (offset > 0) header("Range", "bytes=$offset-")
        }.build()
        val transfer = Transfer(client.newCall(request))
        transfers[model] = transfer
        set(model, OcrDownloadPhase.DOWNLOADING, offset)
        scope.launch {
            var verified = false
            try {
                partial.parentFile?.mkdirs()
                if (partial.length() != model.size || !partial.matches(model)) {
                    if (offset == 0L) partial.delete()
                    transfer.call.execute().use { response ->
                        val append = resumeResponse(response.code, response.header("Content-Range"), offset, model.size)
                        val body = response.body ?: throw IOException("Missing model body")
                        var written = if (append) offset else 0L
                        var lastUpdate = 0L
                        partial.outputStreamFor(append).buffered().use { output ->
                            body.byteStream().use { input ->
                                val buffer = ByteArray(32 * 1024)
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count == -1) break
                                    if (count.toLong() > model.size - written) throw IOException("Unexpected model length")
                                    output.write(buffer, 0, count)
                                    written += count
                                    val now = System.nanoTime()
                                    if (now - lastUpdate >= 200_000_000L) {
                                        synchronized(lock) {
                                            if (transfer.stop == null) set(model, OcrDownloadPhase.DOWNLOADING, written)
                                        }
                                        lastUpdate = now
                                    }
                                }
                            }
                        }
                    }
                }
                verified = partial.length() == model.size && partial.matches(model)
                if (!verified && partial.length() >= model.size) partial.delete()
            } catch (_: IOException) {
                // Keep the partial result for resume after an interrupted transfer.
            } finally {
                synchronized(lock) {
                    val destination = modelFile(model)
                    when {
                        transfer.stop == Stop.DISCARD -> {
                            partial.delete()
                            val saved = onDisk(model)
                            set(model, saved.phase, saved.bytes)
                        }
                        transfer.stop == Stop.PAUSE -> set(model, OcrDownloadPhase.PAUSED, partial.length())
                        verified -> {
                            destination.parentFile?.mkdirs()
                            if (partial.renameTo(destination)) set(model, OcrDownloadPhase.READY, model.size)
                            else set(model, OcrDownloadPhase.FAILED, partial.length())
                        }
                        else -> set(model, OcrDownloadPhase.FAILED, partial.length())
                    }
                    transfers.remove(model)
                }
            }
        }
    }

    fun pause(model: OcrModel) = stop(model, Stop.PAUSE)
    fun discard(model: OcrModel) = stop(model, Stop.DISCARD)

    private fun stop(model: OcrModel, stop: Stop) = synchronized(lock) {
        val active = transfers[model]
        if (active != null) {
            active.stop = stop
            set(model, OcrDownloadPhase.STOPPING)
            active.call.cancel()
        } else if (stop == Stop.DISCARD) {
            partialFile(model).delete()
            modelFile(model).delete()
            val saved = onDisk(model)
            set(model, saved.phase, saved.bytes)
        }
    }

    private fun File.matches(model: OcrModel): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buffer = ByteArray(32 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count == -1) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) } == model.sha256
    }
}

private fun File.outputStreamFor(append: Boolean) = java.io.FileOutputStream(this, append)

/** A server may ignore Range and send the complete model; never append that response. */
internal fun resumeResponse(code: Int, range: String?, offset: Long, size: Long): Boolean = when {
    code == 200 -> false
    code == 206 && offset > 0 && range == "bytes $offset-${size - 1}/$size" -> true
    else -> throw IOException("Invalid model response ($code)")
}

internal class OcrPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("bubble_ocr", Context.MODE_PRIVATE)
    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) { prefs.edit().putBoolean("enabled", value).apply() }
    var language: OcrLanguage
        get() = OcrLanguage.entries.firstOrNull { it.name == prefs.getString("language", null) } ?: OcrLanguage.LATIN
        set(value) { prefs.edit().putString("language", value.name).apply() }

    fun quality(language: OcrLanguage): OcrQuality =
        OcrQuality.entries.firstOrNull { it.name == prefs.getString("quality_${language.name}", null) } ?: OcrQuality.FAST

    fun select(model: OcrModel) {
        prefs.edit().putString("language", model.language.name)
            .putString("quality_${model.language.name}", model.quality.name).apply()
    }

    fun secondaryModel(): OcrModel? = OcrCatalog.models.firstOrNull {
        "${it.language.name}:${it.quality.name}" == prefs.getString("secondary_model", null)
    }?.takeUnless { it.language == language }

    fun selectSecondary(model: OcrModel?) {
        prefs.edit().putString("secondary_model", model?.let { "${it.language.name}:${it.quality.name}" }).apply()
    }

    fun preferredModel() = language.let { OcrCatalog.model(it, quality(it)) }
}
