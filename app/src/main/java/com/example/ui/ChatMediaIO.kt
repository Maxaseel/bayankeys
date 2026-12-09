package com.example.ui

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

private const val MAX_CHAT_IMAGE_BYTES = 30L * 1024L * 1024L
private const val MAX_CHAT_TEXT_CHARS = 250_000

internal fun resolveChatImageModel(context: Context, source: String): Any {
    val trimmed = source.trim()
    if (!trimmed.startsWith("data:image/", ignoreCase = true)) {
        return if (trimmed.startsWith("content://", true) || trimmed.startsWith("file://", true)) {
            Uri.parse(trimmed)
        } else trimmed
    }

    val image = decodeDataImage(trimmed)
    val extension = imageExtension(image.mimeType)
    val fileName = "chat_image_${Integer.toHexString(trimmed.hashCode())}.$extension"
    val cachedFile = File(context.cacheDir, fileName)
    if (!cachedFile.exists() || cachedFile.length() != image.bytes.size.toLong()) {
        val temp = File(context.cacheDir, "$fileName.tmp")
        temp.outputStream().use { it.write(image.bytes) }
        if (!temp.renameTo(cachedFile)) {
            temp.copyTo(cachedFile, overwrite = true)
            temp.delete()
        }
    }
    return Uri.fromFile(cachedFile)
}

internal fun saveChatImageToDownloads(
    context: Context,
    source: String,
    mimeHint: String? = null
): String = withOpenedImage(context, source, mimeHint) { input, mimeType ->
    val extension = imageExtension(mimeType)
    val fileName = "Bayan_Image_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$extension"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val destination = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("تعذر إنشاء ملف في Downloads")
        try {
            resolver.openOutputStream(destination, "w")?.use { output -> copyImageBounded(input, output) }
                ?: error("تعذر فتح ملف Downloads للكتابة")
            val ready = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(destination, ready, null, null)
            "Downloads/$fileName"
        } catch (error: Exception) {
            resolver.delete(destination, null, null)
            throw error
        }
    } else {
        @Suppress("DEPRECATION")
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloads.exists() && !downloads.mkdirs()) error("تعذر إنشاء مجلد Downloads")
        val destination = File(downloads, fileName)
        try {
            FileOutputStream(destination).use { output -> copyImageBounded(input, output) }
            MediaScannerConnection.scanFile(context, arrayOf(destination.absolutePath), arrayOf(mimeType), null)
            destination.absolutePath
        } catch (error: Exception) {
            destination.delete()
            throw error
        }
    }
}

internal fun readChatTextAttachment(context: Context, attachment: ChatAttachment): String {
    val uri = attachment.uri
    val scheme = uri.scheme?.lowercase(Locale.ROOT)
    return when (scheme) {
        "http", "https" -> {
            val connection = (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            try {
                require(connection.responseCode in 200..299) { "تعذر تنزيل الملف النصي" }
                val responseType = connection.contentType?.substringBefore(';')?.trim().orEmpty()
                require(responseType.startsWith("text/", true) || isTextFileLink(uri.toString())) {
                    "الرابط لا يشير إلى ملف نصي"
                }
                connection.inputStream.use(::readBoundedUtf8)
            } finally {
                connection.disconnect()
            }
        }
        else -> {
            val input = context.contentResolver.openInputStream(uri)
                ?: attachment.extractedText?.let { return it }
                ?: error("تعذرت قراءة الملف النصي")
            input.use(::readBoundedUtf8)
        }
    }
}

internal fun isTextChatAttachment(attachment: ChatAttachment): Boolean {
    val mime = attachment.mimeType.lowercase(Locale.ROOT)
    val structuredTextMime = mime in setOf(
        "application/json", "application/ld+json", "application/xml", "text/xml",
        "application/javascript", "application/x-yaml", "application/yaml", "application/x-ndjson"
    )
    return mime.startsWith("text/") || structuredTextMime || isTextFileLink(attachment.name) ||
        isTextFileLink(attachment.uri.toString())
}

private data class DecodedDataImage(val mimeType: String, val bytes: ByteArray)

private fun decodeDataImage(source: String): DecodedDataImage {
    require(source.length <= MAX_CHAT_IMAGE_BYTES * 1.5) { "حجم الصورة أكبر من الحد المسموح" }
    val comma = source.indexOf(',')
    require(comma > 5) { "صيغة data:image غير صالحة" }
    val header = source.substring(0, comma)
    val mimeType = header.substringAfter("data:", "").substringBefore(';').lowercase(Locale.ROOT)
    require(mimeType.startsWith("image/")) { "مصدر البيانات ليس صورة" }
    val encoded = source.substring(comma + 1)
    val bytes = if (header.contains(";base64", ignoreCase = true)) {
        Base64.decode(encoded, Base64.DEFAULT)
    } else {
        percentDecode(encoded)
    }
    require(bytes.isNotEmpty() && bytes.size.toLong() <= MAX_CHAT_IMAGE_BYTES) { "حجم الصورة أكبر من الحد المسموح" }
    return DecodedDataImage(mimeType, bytes)
}

private fun percentDecode(value: String): ByteArray {
    val output = ByteArrayOutputStream(value.length)
    var index = 0
    while (index < value.length) {
        if (value[index] == '%' && index + 2 < value.length) {
            val high = value[index + 1].digitToIntOrNull(16)
            val low = value[index + 2].digitToIntOrNull(16)
            if (high != null && low != null) {
                output.write((high shl 4) or low)
                index += 3
                continue
            }
        }
        output.write(value[index].toString().toByteArray(Charsets.UTF_8))
        index++
    }
    return output.toByteArray()
}

private inline fun <T> withOpenedImage(
    context: Context,
    source: String,
    mimeHint: String?,
    block: (InputStream, String) -> T
): T {
    val trimmed = source.trim()
    if (trimmed.startsWith("data:image/", ignoreCase = true)) {
        val decoded = decodeDataImage(trimmed)
        return ByteArrayInputStream(decoded.bytes).use { block(it, decoded.mimeType) }
    }

    val scheme = Uri.parse(trimmed).scheme?.lowercase(Locale.ROOT)
    if (scheme == "http" || scheme == "https") {
        val connection = (URL(trimmed).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
        }
        try {
            require(connection.responseCode in 200..299) { "فشل تنزيل الصورة" }
            val mimeType = connection.contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)
                ?.takeIf { it.startsWith("image/") }
                ?: mimeHint?.takeIf { it.startsWith("image/", true) }
                ?: guessImageMime(Uri.parse(connection.url.toString()).lastPathSegment)
                ?: error("الرابط لا يعيد صورة")
            connection.inputStream.use { input -> return block(input, mimeType) }
        } finally {
            connection.disconnect()
        }
    }

    val uri = Uri.parse(trimmed)
    val input = context.contentResolver.openInputStream(uri) ?: error("تعذر فتح الصورة")
    val mimeType = context.contentResolver.getType(uri)?.substringBefore(';')?.lowercase(Locale.ROOT)
        ?.takeIf { it.startsWith("image/") }
        ?: mimeHint?.substringBefore(';')?.lowercase(Locale.ROOT)?.takeIf { it.startsWith("image/") }
        ?: guessImageMime(uri.lastPathSegment)
        ?: error("نوع الملف ليس صورة")
    return input.use { block(it, mimeType) }
}

private fun copyImageBounded(input: InputStream, output: java.io.OutputStream) {
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        total += read
        require(total <= MAX_CHAT_IMAGE_BYTES) { "حجم الصورة أكبر من 30MB" }
        output.write(buffer, 0, read)
    }
    require(total > 0) { "الصورة فارغة" }
}

private fun readBoundedUtf8(input: InputStream): String {
    val reader = InputStreamReader(input, Charsets.UTF_8).buffered()
    val content = StringBuilder()
    val buffer = CharArray(4096)
    var truncated = false
    while (content.length < MAX_CHAT_TEXT_CHARS) {
        val count = reader.read(buffer, 0, minOf(buffer.size, MAX_CHAT_TEXT_CHARS - content.length))
        if (count < 0) break
        if (count > 0) content.append(buffer, 0, count)
    }
    if (content.length >= MAX_CHAT_TEXT_CHARS && reader.read() != -1) truncated = true
    val text = content.toString().removePrefix("\uFEFF")
    return if (truncated) "$text\n\n[تم اقتطاع الملف بعد $MAX_CHAT_TEXT_CHARS حرف لحماية الواجهة.]" else text
}

private fun imageExtension(mimeType: String): String = when (mimeType.substringBefore(';').lowercase(Locale.ROOT)) {
    "image/jpeg", "image/jpg" -> "jpg"
    "image/png" -> "png"
    "image/webp" -> "webp"
    "image/gif" -> "gif"
    "image/avif" -> "avif"
    "image/heic", "image/heif" -> "heic"
    else -> "img"
}

private fun guessImageMime(path: String?): String? = when (path?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)) {
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "webp" -> "image/webp"
    "gif" -> "image/gif"
    "avif" -> "image/avif"
    "heic", "heif" -> "image/heic"
    else -> null
}
