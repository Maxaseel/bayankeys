package com.example.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal const val BACKUP_DIRECTORY = "bayankeys"
internal const val MAX_BACKUP_BYTES = 64 * 1024 * 1024

internal fun InputStream.readBackupBytes(limit: Int): ByteArray {
    val result = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = read(buffer)
        if (count < 0) return result.toByteArray()
        require(count <= limit - result.size()) { "Backup data exceeds size limit" }
        result.write(buffer, 0, count)
    }
}

internal object BackupFiles {
    fun read(context: Context, uri: Uri): String =
        checkNotNull(context.contentResolver.openInputStream(uri)).use {
            it.readBackupBytes(MAX_BACKUP_BYTES).toString(Charsets.UTF_8)
        }

    fun save(context: Context, encrypted: String): String {
        val bytes = encrypted.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BACKUP_BYTES) { "Backup exceeds size limit" }
        val date = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date())
        val name = "bayan-keys-$date-${UUID.randomUUID().toString().take(8)}.json"
        if (Build.VERSION.SDK_INT >= 29) saveToDownloads(context, name, bytes)
        else saveToLegacyDownloads(name, bytes)
        return name
    }

    @RequiresApi(29)
    private fun saveToDownloads(context: Context, name: String, bytes: ByteArray) {
        val resolver = context.contentResolver
        val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$BACKUP_DIRECTORY/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }))
        try {
            checkNotNull(resolver.openOutputStream(uri)).use { it.write(bytes) }
            check(resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null) == 1)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }

    @Suppress("DEPRECATION")
    private fun saveToLegacyDownloads(name: String, bytes: ByteArray) {
        val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), BACKUP_DIRECTORY)
        check(folder.mkdirs() || folder.isDirectory)
        val temporary = File.createTempFile(".backup-", ".tmp", folder)
        try {
            temporary.writeBytes(bytes)
            check(temporary.renameTo(File(folder, name)))
        } finally {
            temporary.delete()
        }
    }
}
