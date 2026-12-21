package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.model.ImportedFont
import com.example.util.loadImportedTypeface
import com.example.util.readBackupBytes
import java.io.File
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

internal class ImportedFonts(private val context: Context) {
    companion object {
        const val MAX_FONT_BYTES = 16 * 1024 * 1024
        const val MAX_LIBRARY_BYTES = 16 * 1024 * 1024
        const val MAX_FONTS = 50

        fun validId(id: String?): Boolean =
            id != null && runCatching { UUID.fromString(id).toString() == id }.getOrDefault(false)
    }

    private val folder get() = File(context.filesDir, "imported-fonts")

    fun file(id: String?): File? {
        if (!validId(id)) return null
        return File(folder, "$id.font").takeIf { it.isFile }
    }

    fun decode(raw: String?): List<ImportedFont> = runCatching {
        val array = JSONArray(raw ?: "[]")
        require(array.length() <= MAX_FONTS)
        (0 until array.length()).map { index ->
            val entry = array.getJSONObject(index)
            val id = entry.getString("id")
            val name = entry.getString("name")
            require(validId(id) && name.isNotBlank() && name.length <= 120)
            ImportedFont(id, name)
        }.also { fonts -> require(fonts.map { it.id }.distinct().size == fonts.size) }
    }.getOrDefault(emptyList())

    fun encode(fonts: List<ImportedFont>): String = JSONArray().apply {
        fonts.forEach { put(JSONObject().put("id", it.id).put("name", it.name)) }
    }.toString()

    private fun write(bytes: ByteArray): File {
        require(bytes.size in 12..MAX_FONT_BYTES)
        val signature = bytes.take(4).toByteArray()
        require(signature.contentEquals(byteArrayOf(0, 1, 0, 0)) ||
            signature.contentEquals("OTTO".toByteArray()) ||
            signature.contentEquals("ttcf".toByteArray()) ||
            signature.contentEquals("true".toByteArray())) { "Unsupported font format" }
        check(folder.mkdirs() || folder.isDirectory)
        val file = File(folder, "${UUID.randomUUID()}.font")
        try {
            file.outputStream().use { it.write(bytes) }
            loadImportedTypeface(file)
            return file
        } catch (error: Exception) {
            file.delete()
            throw IllegalArgumentException("Invalid font", error)
        }
    }

    data class ImportResult(val font: ImportedFont, val added: Boolean)

    fun findDuplicate(candidate: File, existing: List<ImportedFont>): ImportedFont? {
        val bytes = candidate.readBytes()
        return existing.firstOrNull { font ->
            val other = file(font.id)
            other != null && other.length() == bytes.size.toLong() && other.readBytes().contentEquals(bytes)
        }
    }

    fun import(uri: Uri, existing: List<ImportedFont>): ImportResult {
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull()?.takeIf(String::isNotBlank) ?: uri.lastPathSegment ?: "Imported font"
        val safeName = name.substringAfterLast('/').substringAfterLast('\\').trim().take(120)
            .ifBlank { "Imported font" }
        val bytes = checkNotNull(context.contentResolver.openInputStream(uri)).use { it.readBackupBytes(MAX_FONT_BYTES) }
        existing.firstOrNull { font ->
            val other = file(font.id)
            other != null && other.length() == bytes.size.toLong() && other.readBytes().contentEquals(bytes)
        }?.let { return ImportResult(it, false) }
        require(existing.size < MAX_FONTS) { "Too many fonts" }
        val currentSize = existing.sumOf { font -> (file(font.id) ?: error("Missing imported font")).length() }
        require(currentSize + bytes.size <= MAX_LIBRARY_BYTES) { "Font library exceeds size limit" }
        val created = write(bytes)
        return ImportResult(ImportedFont(created.name.removeSuffix(".font"), safeName), true)
    }

    fun export(fonts: List<ImportedFont>): JSONArray {
        require(fonts.size <= MAX_FONTS)
        var remaining = MAX_LIBRARY_BYTES
        return JSONArray().apply {
            fonts.forEach { font ->
                val bytes = checkNotNull(file(font.id)) { "Imported font is missing" }.inputStream()
                    .use { it.readBackupBytes(minOf(MAX_FONT_BYTES, remaining)) }
                remaining -= bytes.size
                put(JSONObject().put("id", font.id).put("name", font.name)
                    .put("data", Base64.encodeToString(bytes, Base64.NO_WRAP)))
            }
        }
    }

    data class Restored(val fonts: List<ImportedFont>, val oldToNew: Map<String, String>)

    fun restore(entries: JSONArray): Restored {
        require(entries.length() <= MAX_FONTS)
        var remaining = MAX_LIBRARY_BYTES
        val newFonts = mutableListOf<ImportedFont>()
        val mapping = mutableMapOf<String, String>()
        try {
            for (i in 0 until entries.length()) {
                val item = entries.getJSONObject(i)
                val oldId = item.getString("id")
                val name = item.getString("name")
                require(validId(oldId) && oldId !in mapping && name.isNotBlank() && name.length <= 120)
                val encoded = item.getString("data")
                require(encoded.length <= ((minOf(remaining, MAX_FONT_BYTES) + 2) / 3) * 4)
                val bytes = Base64.decode(encoded, Base64.NO_WRAP)
                require(bytes.size <= remaining)
                remaining -= bytes.size
                val id = write(bytes).name.removeSuffix(".font")
                mapping[oldId] = id
                newFonts += ImportedFont(id, name)
            }
            return Restored(newFonts, mapping)
        } catch (error: Exception) {
            newFonts.forEach { file(it.id)?.delete() }
            throw error
        }
    }
}
