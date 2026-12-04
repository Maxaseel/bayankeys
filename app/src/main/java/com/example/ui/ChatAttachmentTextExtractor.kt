package com.example.ui

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.InputStream
import java.io.InputStreamReader

/** Extracts user-selected text safely within explicit resource limits. */
internal object ChatAttachmentTextExtractor {
    const val MAX_TEXT_CHARS = 12_000
    const val MAX_PDF_CHARS = 24_000
    const val MAX_PDF_PAGES = 20
    const val MAX_PDF_BYTES = 20L * 1024 * 1024

    @Volatile
    private var pdfBoxInitialized = false
    private val initializationLock = Any()

    fun readUtf8(input: InputStream): String {
        val reader = InputStreamReader(input, Charsets.UTF_8).buffered()
        val content = StringBuilder(MAX_TEXT_CHARS + 1)
        val buffer = CharArray(2048)
        while (content.length <= MAX_TEXT_CHARS) {
            val length = minOf(buffer.size, MAX_TEXT_CHARS + 1 - content.length)
            val count = reader.read(buffer, 0, length)
            if (count < 0) break
            if (count > 0) content.append(buffer, 0, count)
        }
        val truncated = content.length > MAX_TEXT_CHARS
        if (truncated) content.setLength(MAX_TEXT_CHARS)
        val text = content.toString().removePrefix("\uFEFF")
        return if (truncated) {
            "$text\n\n[تنبيه: تجاوز الملف الحد الأقصى البالغ $MAX_TEXT_CHARS حرفاً؛ أُرفق الجزء الأول فقط.]"
        } else text
    }

    fun extractPdf(context: Context, uri: Uri, sizeBytes: Long): String {
        if (sizeBytes > MAX_PDF_BYTES) {
            return "[تنبيه: حجم PDF يتجاوز الحد المسموح (20MB)، ولم يُفتح الملف.]"
        }
        return try {
            if (!pdfBoxInitialized) synchronized(initializationLock) {
                if (!pdfBoxInitialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    pdfBoxInitialized = true
                }
            }
            val stream = context.contentResolver.openInputStream(uri)
                ?: return "[تنبيه: تعذرت قراءة ملف PDF من موضعه.]"
            stream.use { input ->
                PDDocument.load(input).use { document ->
                    val totalPages = document.numberOfPages
                    val pagesToRead = minOf(totalPages, MAX_PDF_PAGES)
                    if (pagesToRead == 0) return "[تنبيه: لا يحتوي ملف PDF على صفحات قابلة للقراءة.]"
                    val stripper = PDFTextStripper().apply {
                        startPage = 1
                        endPage = pagesToRead
                        sortByPosition = true
                    }
                    val extracted = stripper.getText(document).trim()
                    if (extracted.isBlank()) {
                        "[تنبيه: لم يُعثر على نص قابل للاستخراج في صفحات PDF المحددة؛ قد يكون الملف ممسوحاً ضوئياً أو مؤلفاً من صور. لا تخمّن محتواه من اسم الملف.]"
                    } else {
                        val textTruncated = extracted.length > MAX_PDF_CHARS
                        buildString {
                            append("[نص مستخرج من PDF: الصفحات 1-$pagesToRead من $totalPages]\n")
                            append(if (textTruncated) extracted.take(MAX_PDF_CHARS) else extracted)
                            if (totalPages > MAX_PDF_PAGES || textTruncated) {
                                append("\n\n[تنبيه: اقتصر استخراج PDF على أول $pagesToRead صفحة وبحد أقصى $MAX_PDF_CHARS حرفاً.")
                                if (totalPages > MAX_PDF_PAGES) append("؛ عدد صفحات الملف $totalPages")
                                if (textTruncated) append("؛ تم اقتطاع النص الزائد")
                                append("]")
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            "[تنبيه: تعذر استخراج نص PDF. قد يكون الملف مشفراً أو تالفاً أو غير مدعوم؛ لا تخمّن محتواه من اسم الملف.]"
        }
    }
}
