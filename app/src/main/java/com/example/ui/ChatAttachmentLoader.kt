package com.example.ui

import android.content.Context
import android.net.Uri
import java.util.Locale

internal fun readChatAttachment(context: Context, uri: Uri): ChatAttachment {
    val resolver = context.contentResolver
    val mime = resolver.getType(uri) ?: "application/octet-stream"
    val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
    } ?: uri.lastPathSegment ?: "attachment"
    val size = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
        if (cursor.moveToFirst() && index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else 0L
    } ?: 0L
    val extension = name.substringAfterLast('.', "").lowercase(Locale.US)
    val isPdf = mime.equals("application/pdf", ignoreCase = true) || extension == "pdf"
    val isText = mime.startsWith("text/", ignoreCase = true) ||
        isTextFileLink(name) || isTextFileLink(uri.toString())
    val extracted = when {
        isPdf -> ChatAttachmentTextExtractor.extractPdf(context, uri, size)
        isText -> resolver.openInputStream(uri)?.use(ChatAttachmentTextExtractor::readUtf8)
            ?: "[تنبيه: تعذرت قراءة محتوى الملف النصي.]"
        else -> null
    }
    return ChatAttachment(uri, name, mime, size, extracted)
}
