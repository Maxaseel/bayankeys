package com.example.data.dictionary

import java.io.File
import java.util.BitSet

/** Reader for static LatinIME dictionaries (versions 2, 201 and 202).
 * Format based on Android Open Source Project LatinIME, Apache License 2.0:
 * https://android.googlesource.com/platform/packages/inputmethods/LatinIME/
 */
internal class AospDictionaryReader(file: File) {
    data class Header(val locale: String, val id: String, val description: String)
    private val bytes = file.also { require(it.length() in 13..MAX_BYTES.toLong()) { "Invalid dictionary size" } }.readBytes()
    private val visited = BitSet(bytes.size)
    private var position = 0
    private var codePoints: IntArray? = null
    val header: Header
    private val root: Int

    init {
        require(bytes.size in 13..MAX_BYTES) { "Invalid dictionary size" }
        require(readUInt(4) == 0x9bc13afeL) { "Invalid dictionary signature" }
        require(readUInt(2).toInt() in setOf(2, 201, 202)) { "Unsupported dictionary format" }
        readUInt(2)
        val headerSize = readUInt(4).toInt()
        require(headerSize in 12 until bytes.size) { "Invalid dictionary header" }
        val attributes = mutableMapOf<String, String>()
        while (position < headerSize) {
            val key = readString(null, 256)
            val value = readString(null, 4096)
            require(position <= headerSize && key.isNotEmpty()) { "Invalid dictionary header" }
            attributes[key] = value
        }
        root = position
        codePoints = attributes["codePointTable"]?.codePoints()?.toArray()?.also {
            require(it.size >= 224) { "Invalid dictionary character table" }
        }
        val locale = attributes["locale"].orEmpty().trim().replace('_', '-')
        require(locale.matches(Regex("[A-Za-z]{2,8}(-[A-Za-z0-9]{2,8})*"))) { "Missing dictionary language" }
        header = Header(locale, attributes["dictionary"].orEmpty(), attributes["description"].orEmpty())
    }

    fun readWords(onWord: (String, Int) -> Unit) {
        val stack = ArrayDeque<Pair<Int, String>>()
        stack.add(root to "")
        var emitted = 0
        while (stack.isNotEmpty()) {
            val (offset, prefix) = stack.removeLast()
            require(offset in root until bytes.size && !visited[offset]) { "Invalid dictionary tree" }
            visited.set(offset)
            position = offset
            var count = readUInt(1).toInt()
            if (count and 0x80 != 0) count = ((count and 0x7f) shl 8) or readUInt(1).toInt()
            require(count > 0) { "Empty dictionary node" }
            repeat(count) {
                val flags = readUInt(1).toInt()
                val part = if (flags and 0x20 != 0) readString(codePoints, 48) else {
                    val cp = readCodePoint(codePoints)
                    require(cp >= 0) { "Invalid dictionary character" }
                    String(Character.toChars(cp))
                }
                val word = prefix + part
                require(word.isNotEmpty() && word.codePointCount(0, word.length) <= 48) { "Invalid dictionary word" }
                if (flags and 0x10 != 0) {
                    val frequency = readUInt(1).toInt()
                    if (flags and 0x02 == 0) {
                        emitted++
                        onWord(word, frequency)
                    }
                }
                val childSize = flags ushr 6
                if (childSize > 0) {
                    val base = position
                    val relative = readUInt(childSize).toInt()
                    val child = base.toLong() + relative
                    require(relative > 0 && child < bytes.size) { "Invalid dictionary child" }
                    stack.add(child.toInt() to word)
                }
                if (flags and 0x08 != 0) {
                    val size = readUInt(2).toInt()
                    require(size >= 2 && position.toLong() + size - 2 <= bytes.size) { "Invalid dictionary shortcuts" }
                    position += size - 2
                }
                if (flags and 0x04 != 0) {
                    var more: Boolean
                    var n = 0
                    do {
                        val f = readUInt(1).toInt()
                        val length = (f ushr 4) and 3
                        require(length > 0 && ++n <= 10000) { "Invalid dictionary bigrams" }
                        readUInt(length)
                        more = f and 0x80 != 0
                    } while (more)
                }
            }
        }
        require(emitted > 0) { "Dictionary contains no usable words" }
    }

    private fun readUInt(size: Int): Long {
        require(size in 1..4 && position >= 0 && position.toLong() + size <= bytes.size) { "Truncated dictionary" }
        var value = 0L
        repeat(size) { value = (value shl 8) or (bytes[position++].toInt() and 0xff).toLong() }
        return value
    }

    private fun readCodePoint(table: IntArray?): Int {
        val first = readUInt(1).toInt()
        if (first == 31) return -1
        val cp = when {
            first < 32 -> (first shl 16) or readUInt(2).toInt()
            table != null -> table[first - 32]
            else -> first
        }
        require(Character.isValidCodePoint(cp) && cp !in 0xd800..0xdfff) { "Invalid dictionary character" }
        return cp
    }

    private fun readString(table: IntArray?, max: Int): String {
        val output = StringBuilder()
        var count = 0
        while (true) {
            val cp = readCodePoint(table)
            if (cp == -1) return output.toString()
            require(++count <= max) { "Dictionary string is too long" }
            output.appendCodePoint(cp)
        }
    }

    companion object { const val MAX_BYTES = 64 * 1024 * 1024 }
}
