package com.example.data.remote

import com.example.data.model.AiProviderConfig
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Structure is stored verbatim. Only visible subtitle fragments are sent to providers. */
internal class SrtDocument private constructor(
    private val parts: List<Part>,
    val fragments: List<String>
) {
    private data class Part(val original: String, val fragment: Int? = null)

    fun render(translations: List<String>): String {
        require(translations.size == fragments.size)
        return buildString {
            parts.forEach { part -> append(part.fragment?.let { translations[it] } ?: part.original) }
        }
    }

    companion object {
        private val line = Regex("([^\\r\\n]*)(\\r\\n|\\n|\\r|$)")
        private val timing = Regex("[ \\t]*[0-9]{2,}:[0-5][0-9]:[0-5][0-9][.,][0-9]{3}[ \\t]*-->[ \\t]*[0-9]{2,}:[0-5][0-9]:[0-5][0-9][.,][0-9]{3}.*")
        private val markup = Regex("""</?[A-Za-z][^<>]*>|\{\\[^}]+\}""")

        fun parse(source: String): SrtDocument {
            val parts = mutableListOf<Part>()
            val fragments = mutableListOf<String>()
            var phase = 0 // index, timestamp, text
            var captionTextLines = 0
            var captionCount = 0
            fun visible(text: String) {
                val trimmed = text.trim()
                if (trimmed.isEmpty()) {
                    parts += Part(text)
                    return
                }
                parts += Part(text.takeWhile(Char::isWhitespace))
                parts += Part(trimmed, fragments.size)
                fragments += trimmed
                parts += Part(text.takeLastWhile(Char::isWhitespace))
            }
            for (match in line.findAll(source)) {
                if (match.value.isEmpty()) continue
                val raw = match.groupValues[1]
                val text = if (match.range.first == 0) raw.removePrefix("\uFEFF") else raw
                val separator = match.groupValues[2]
                if (text.isBlank()) {
                    require(phase == 0 || (phase == 2 && captionTextLines > 0)) { "Incomplete SRT cue" }
                    phase = 0
                    parts += Part(raw + separator)
                    continue
                }
                when (phase) {
                    0 -> {
                        require(text.trim().matches(Regex("[0-9]+"))) { "Invalid SRT cue number" }
                        parts += Part(raw)
                        phase = 1
                    }
                    1 -> {
                        require(timing.matches(text)) { "Invalid SRT timing line" }
                        parts += Part(raw)
                        phase = 2
                        captionTextLines = 0
                        captionCount++
                    }
                    else -> {
                        require(!timing.matches(text)) { "Missing SRT cue separator" }
                        var cursor = 0
                        for (tag in markup.findAll(text)) {
                            visible(text.substring(cursor, tag.range.first))
                            parts += Part(tag.value)
                            cursor = tag.range.last + 1
                        }
                        visible(text.substring(cursor))
                        captionTextLines++
                    }
                }
                parts += Part(separator)
            }
            require(captionCount > 0 && (phase == 0 || (phase == 2 && captionTextLines > 0))) { "Incomplete SRT file" }
            require(fragments.isNotEmpty()) { "SRT file has no caption text" }
            return SrtDocument(parts, fragments)
        }
    }
}

internal data class SubtitleEncoding(val charset: Charset, val bom: ByteArray) {
    fun encode(text: String) = bom + text.toByteArray(charset)
    companion object {
        val Utf8 = SubtitleEncoding(Charsets.UTF_8, byteArrayOf())
        fun decode(bytes: ByteArray): Pair<String, SubtitleEncoding> {
            val markers = listOf(
                SubtitleEncoding(Charsets.UTF_8, byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())),
                SubtitleEncoding(Charsets.UTF_16LE, byteArrayOf(0xFF.toByte(), 0xFE.toByte())),
                SubtitleEncoding(Charsets.UTF_16BE, byteArrayOf(0xFE.toByte(), 0xFF.toByte()))
            )
            val encoding = markers.firstOrNull { marker ->
                marker.bom.indices.all { i -> bytes.getOrNull(i) == marker.bom[i] }
            } ?: Utf8
            val text = encoding.charset.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes, encoding.bom.size, bytes.size - encoding.bom.size)).toString()
            return text to encoding
        }
    }
}

internal data class SubtitleLanguage(val label: String, val code: String, val deepLCode: String)

internal data class SrtTranslationResult(val content: String, val usedFallback: Boolean)

internal class SrtTranslationFailure : IllegalStateException()

internal suspend fun translateSrt(
    source: SrtDocument,
    routes: List<AiProviderConfig>,
    translate: suspend (String, AiProviderConfig) -> String,
    onProgress: (Int, Int) -> Unit = { _, _ -> }
): SrtTranslationResult {
    require(routes.isNotEmpty())
    val translations = mutableListOf<String>()
    var routeIndex = 0
    var cursor = 0

    fun clean(text: String): String = text.replace(Regex("[\\r\\n]+"), " ").trim().also {
        require(it.isNotBlank() && !it.contains("[[BAYAN_SRT_") && !it.contains(Regex("</?[A-Za-z][^<>]*>")))
    }

    while (cursor < source.fragments.size) {
        currentCoroutineContext().ensureActive()
        var end = cursor + 1
        var length = source.fragments[cursor].length
        while (end < source.fragments.size && end - cursor < 12 && length + source.fragments[end].length <= 2400) {
            length += source.fragments[end++].length
        }
        val items = source.fragments.subList(cursor, end)
        var translated: List<String>? = null
        while (routeIndex < routes.size && translated == null) {
            try {
                val config = routes[routeIndex]
                translated = if (items.size == 1) listOf(clean(translate(items.single(), config))) else {
                    val joined = items.mapIndexed { index, text -> "[[BAYAN_SRT_$index]] $text" }.joinToString("\n")
                    val returned = translate(joined, config)
                    val labels = Regex("""\[\[BAYAN_SRT_([0-9]+)]]""").findAll(returned).toList()
                    if (labels.map { it.groupValues[1].toIntOrNull() } == items.indices.toList() &&
                        returned.substring(0, labels.first().range.first).isBlank()
                    ) {
                        labels.mapIndexed { i, label ->
                            clean(returned.substring(label.range.last + 1, labels.getOrNull(i + 1)?.range?.first ?: returned.length))
                        }
                    } else {
                        // Some translators normalize marker text. Isolated requests still preserve each line.
                        items.map { currentCoroutineContext().ensureActive(); clean(translate(it, config)) }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                routeIndex++
            }
        }
        translations.addAll(translated ?: throw SrtTranslationFailure())
        cursor = end
        onProgress(cursor, source.fragments.size)
    }
    return SrtTranslationResult(source.render(translations), routeIndex > 0)
}
