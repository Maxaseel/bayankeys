package com.example.ocrengine

import android.app.Service
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.ParcelFileDescriptor
import com.example.ocripc.IOcrEngine
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

class OcrEngineService : Service() {
    private val allowedLanguages = setOf("Latin", "eng", "por", "chi_sim", "chi_tra",
        "Devanagari", "jpn", "kor", "Cyrillic", "ara")

    private val engine = object : IOcrEngine.Stub() {
        override fun recognize(image: ParcelFileDescriptor, model: ParcelFileDescriptor, language: String): String? =
            recognizeLines(image, model, language, null, null)?.joinToString("\n") { it.getString("text").orEmpty() }

        @Synchronized
        override fun recognizeLines(image: ParcelFileDescriptor, model: ParcelFileDescriptor, language: String,
            secondModel: ParcelFileDescriptor?, secondLanguage: String?): List<Bundle>? {
            val work = File(cacheDir, "ocr-request")
            return try {
                if (language !in allowedLanguages || (secondModel == null) != (secondLanguage == null) ||
                    secondLanguage != null && (secondLanguage !in allowedLanguages || secondLanguage == language)) return null
                work.deleteRecursively()
                check(File(work, "tessdata").mkdirs())
                fun install(fd: ParcelFileDescriptor, code: String) {
                    ParcelFileDescriptor.AutoCloseInputStream(fd.dup()).use { input ->
                        File(work, "tessdata/$code.traineddata").outputStream().use { output ->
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
                }
                install(model, language)
                if (secondModel != null && secondLanguage != null) install(secondModel, secondLanguage)

                val bitmap = ParcelFileDescriptor.AutoCloseInputStream(image.dup()).use {
                    BitmapFactory.decodeStream(it)
                } ?: return null
                try {
                    if (bitmap.width.toLong() * bitmap.height > 8_000_000) return null
                    val api = TessBaseAPI()
                    try {
                        if (!api.init(work.absolutePath, listOfNotNull(language, secondLanguage).joinToString("+"), TessBaseAPI.OEM_LSTM_ONLY)) return null
                        api.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                        api.setImage(bitmap)
                        api.utF8Text ?: return null // Run recognition before obtaining the line iterator.
                        val iterator = api.resultIterator ?: return null
                        try {
                            val level = TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE
                            val lines = mutableListOf<Bundle>()
                            iterator.begin()
                            do {
                                val text = iterator.getUTF8Text(level)?.trim()?.take(512) ?: continue
                                val bounds = iterator.getBoundingRect(level) ?: continue
                                if (text.isNotEmpty() && !bounds.isEmpty) lines += Bundle().apply {
                                    putString("text", text)
                                    putIntArray("bounds", intArrayOf(bounds.left, bounds.top, bounds.right, bounds.bottom))
                                }
                            } while (lines.size < 128 && iterator.next(level))
                            lines
                        } finally {
                            iterator.delete()
                        }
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
                for (fd in listOfNotNull(image, model, secondModel)) runCatching { fd.close() }
            }
        }
    }

    override fun onBind(intent: Intent) = engine
}
