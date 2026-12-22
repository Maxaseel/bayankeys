package com.example.ocrengine

import android.app.Service
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.ParcelFileDescriptor
import com.example.ocripc.IOcrEngine
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

class OcrEngineService : Service() {
    private val allowedLanguages = setOf("Latin", "eng", "por", "chi_sim", "chi_tra",
        "Devanagari", "jpn", "kor", "Cyrillic", "ara")

    private val engine = object : IOcrEngine.Stub() {
        @Synchronized
        override fun recognize(image: ParcelFileDescriptor, model: ParcelFileDescriptor, language: String): String? {
            if (language !in allowedLanguages) return null
            val work = File(cacheDir, "ocr-request").apply { deleteRecursively(); mkdirs() }
            val trainedData = File(work, "tessdata/$language.traineddata")
            return try {
                trainedData.parentFile!!.mkdirs()
                ParcelFileDescriptor.AutoCloseInputStream(model).use { input ->
                    trainedData.outputStream().use { output ->
                        val bytes = ByteArray(32768)
                        var total = 0L
                        while (true) {
                            val count = input.read(bytes)
                            if (count < 0) break
                            total += count
                            require(total <= 110_000_000)
                            output.write(bytes, 0, count)
                        }
                    }
                }
                val bitmap = ParcelFileDescriptor.AutoCloseInputStream(image).use {
                    BitmapFactory.decodeStream(it)
                } ?: return null
                try {
                    if (bitmap.width.toLong() * bitmap.height > 8_000_000) return null
                    val api = TessBaseAPI()
                    try {
                        if (!api.init(work.absolutePath, language, TessBaseAPI.OEM_LSTM_ONLY)) return null
                        api.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                        api.setImage(bitmap)
                        api.utF8Text?.trim()?.take(60_000)
                    } finally {
                        api.recycle()
                    }
                } finally {
                    bitmap.recycle()
                }
            } catch (_: Exception) {
                null
            } catch (_: LinkageError) {
                null
            } finally {
                work.deleteRecursively()
            }
        }
    }

    override fun onBind(intent: Intent) = engine
}
