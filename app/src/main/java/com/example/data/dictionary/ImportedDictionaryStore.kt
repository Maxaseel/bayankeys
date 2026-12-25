package com.example.data.dictionary

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.model.KeyboardLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class ImportedDictionary(val id: String, val name: String, val locale: String, val layout: KeyboardLanguage, val wordCount: Int)

/** Imported words live separately from the user's learned words. */
class ImportedDictionaryStore(private val context: Context) {
    private val folder = File(context.filesDir, "imported-dictionaries").apply { mkdirs() }
    private val lock = Mutex()
    private val mutableDictionaries = MutableStateFlow(loadDictionaries())
    val dictionaries: StateFlow<List<ImportedDictionary>> = mutableDictionaries

    suspend fun import(uri: Uri, layout: KeyboardLanguage, normalize: (String, KeyboardLanguage) -> String): ImportedDictionary =
        importSource(uri, layout, normalize, UUID.randomUUID().toString(), null)

    private suspend fun importSource(uri: Uri, layout: KeyboardLanguage, normalize: (String, KeyboardLanguage) -> String,
        id: String, nameOverride: String?): ImportedDictionary = withContext(Dispatchers.IO) {
        lock.withLock {
            require(id.matches(Regex("[a-f0-9-]{36}")) && mutableDictionaries.value.none { it.id == id }) { "Dictionary already exists" }
            val name = nameOverride ?: runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst()) it.getString(0) else null
                }
            }.getOrNull()?.take(160) ?: uri.lastPathSegment?.takeLast(160) ?: "dictionary.dict"
            val raw = File(folder, "$id.part")
            val index = File(folder, "$id.index-part")
            val rawFinal = File(folder, "$id.dict")
            val indexFinal = File(folder, "$id.sqlite")
            val coroutine = currentCoroutineContext()
            var complete = false
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    raw.outputStream().buffered().use { output ->
                        val buffer = ByteArray(65536)
                        var size = 0L
                        while (true) {
                            coroutine.ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            size += count
                            require(size <= AospDictionaryReader.MAX_BYTES) { "Dictionary file is too large" }
                            output.write(buffer, 0, count)
                        }
                    }
                } ?: error("Cannot open dictionary file")
                val reader = AospDictionaryReader(raw)
                var wordCount = 0
                val db = SQLiteDatabase.openOrCreateDatabase(index, null)
                try {
                    db.execSQL("CREATE TABLE words (normalized TEXT NOT NULL, word TEXT NOT NULL, frequency INTEGER NOT NULL, PRIMARY KEY(normalized, word)) WITHOUT ROWID")
                    db.execSQL("CREATE TABLE metadata (name TEXT NOT NULL, locale TEXT NOT NULL, layout TEXT NOT NULL, count INTEGER NOT NULL)")
                    db.beginTransaction()
                    try {
                        val insert = db.compileStatement("INSERT OR IGNORE INTO words(normalized, word, frequency) VALUES (?, ?, ?)")
                        try {
                            reader.readWords { word, frequency ->
                                if (wordCount % 2048 == 0) coroutine.ensureActive()
                                val normalized = normalize(word, layout)
                                if (normalized.isNotBlank()) {
                                    insert.bindString(1, normalized)
                                    insert.bindString(2, word)
                                    insert.bindLong(3, frequency.toLong())
                                    insert.executeInsert()
                                    wordCount++
                                }
                            }
                        } finally { insert.close() }
                        wordCount = db.rawQuery("SELECT COUNT(*) FROM words", null).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
                        require(wordCount > 0) { "Dictionary contains no usable words" }
                        db.execSQL("INSERT INTO metadata(name, locale, layout, count) VALUES (?, ?, ?, ?)", arrayOf<Any>(name, reader.header.locale, layout.code, wordCount))
                        db.setTransactionSuccessful()
                    } finally { db.endTransaction() }
                } finally { db.close() }
                coroutine.ensureActive()
                check(raw.renameTo(rawFinal)) { "Cannot save dictionary" }
                check(index.renameTo(indexFinal)) { "Cannot save dictionary index" }
                complete = true
                val result = ImportedDictionary(id, name, reader.header.locale, layout, wordCount)
                mutableDictionaries.value = loadDictionaries()
                result
            } finally {
                raw.delete()
                index.delete()
                if (!complete) { rawFinal.delete(); indexFinal.delete() }
            }
        }
    }

    suspend fun exportBackup(): JSONArray = withContext(Dispatchers.IO) {
        lock.withLock {
            JSONArray().apply {
                mutableDictionaries.value.forEach { entry ->
                    val file = File(folder, "${entry.id}.dict")
                    require(file.isFile && file.length() in 13..AospDictionaryReader.MAX_BYTES.toLong()) { "Dictionary file is missing" }
                    put(JSONObject().put("id", entry.id).put("name", entry.name).put("layout", entry.layout.code)
                        .put("data", Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)))
                }
            }
        }
    }

    suspend fun restoreBackup(array: JSONArray, normalize: (String, KeyboardLanguage) -> String) = withContext(Dispatchers.IO) {
        val added = mutableListOf<String>()
        try {
            require(array.length() <= 100) { "Too many dictionaries" }
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val id = item.getString("id")
                require(id.matches(Regex("[a-f0-9-]{36}"))) { "Invalid dictionary id" }
                val name = item.getString("name").take(160)
                val layout = KeyboardLanguage.entries.firstOrNull { it.code == item.getString("layout") }
                    ?: error("Invalid keyboard layout")
                if (mutableDictionaries.value.any { it.id == id }) continue
                val encoded = item.getString("data")
                require(encoded.length <= (AospDictionaryReader.MAX_BYTES.toLong() * 4 / 3 + 4)) { "Dictionary file is too large" }
                val bytes = Base64.decode(encoded, Base64.NO_WRAP)
                val temp = File.createTempFile("dictionary-restore-", ".dict", context.cacheDir)
                try {
                    temp.writeBytes(bytes)
                    importSource(Uri.fromFile(temp), layout, normalize, id, name)
                    added.add(id)
                } finally { temp.delete() }
            }
        } catch (failure: Throwable) {
            // Existing dictionaries are preserved if an imported backup is invalid or cancelled.
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { added.forEach { delete(it) } }
            throw failure
        }
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        lock.withLock {
            val entry = mutableDictionaries.value.firstOrNull { it.id == id } ?: return@withLock
            File(folder, "${entry.id}.sqlite").delete()
            File(folder, "${entry.id}.dict").delete()
            mutableDictionaries.value = loadDictionaries()
        }
    }

    fun search(prefix: String, layout: KeyboardLanguage, limit: Int = 8): List<String> {
        if (prefix.isBlank()) return emptyList()
        val matches = mutableListOf<Pair<String, Int>>()
        for (entry in mutableDictionaries.value.filter { it.layout == layout }) {
            val file = File(folder, "${entry.id}.sqlite")
            runCatching {
                SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                    db.rawQuery("SELECT word, frequency FROM words WHERE normalized >= ? AND normalized < ? ORDER BY frequency DESC LIMIT ?",
                        arrayOf(prefix, prefix + "\uDBFF\uDFFF", limit.toString())).use { cursor ->
                        while (cursor.moveToNext()) matches.add(cursor.getString(0) to cursor.getInt(1))
                    }
                }
            }
        }
        return matches.sortedByDescending { it.second }.map { it.first }.distinct().take(limit)
    }

    /** Bounded local candidate set for a glide starting on [prefix]. */
    fun glideWords(prefix: String, layout: KeyboardLanguage, limit: Int = 8000): List<Pair<String, Int>> {
        if (prefix.isBlank()) return emptyList()
        val matches = mutableListOf<Pair<String, Int>>()
        for (entry in mutableDictionaries.value.filter { it.layout == layout }) {
            if (matches.size >= limit.coerceIn(1, 8000)) break
            val file = File(folder, "${entry.id}.sqlite")
            runCatching {
                SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                    db.rawQuery("SELECT word, frequency FROM words WHERE normalized >= ? AND normalized < ? ORDER BY frequency DESC LIMIT ?",
                        arrayOf(prefix, prefix + "\uDBFF\uDFFF", (limit.coerceIn(1, 8000) - matches.size).toString())).use { cursor ->
                        while (cursor.moveToNext()) matches.add(cursor.getString(0) to cursor.getInt(1))
                    }
                }
            }
        }
        return matches.sortedByDescending { it.second }.distinctBy { it.first }.take(limit.coerceIn(1, 8000))
    }

    private fun loadDictionaries(): List<ImportedDictionary> = folder.listFiles { f -> f.name.endsWith(".sqlite") }.orEmpty().mapNotNull { file ->
        runCatching {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                db.rawQuery("SELECT name, locale, layout, count FROM metadata LIMIT 1", null).use { cursor ->
                    if (!cursor.moveToFirst()) null else {
                        val layout = KeyboardLanguage.entries.firstOrNull { it.code == cursor.getString(2) } ?: return@use null
                        ImportedDictionary(file.name.removeSuffix(".sqlite"), cursor.getString(0), cursor.getString(1), layout, cursor.getInt(3))
                    }
                }
            }
        }.getOrNull()
    }.sortedBy { it.name.lowercase() }
}
