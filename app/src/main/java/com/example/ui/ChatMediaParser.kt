package com.example.ui

/** A renderable portion of assistant output: ordinary text, image source, or text-file link. */
internal data class ChatResponsePart(
    val text: String? = null,
    val imageSource: String? = null,
    val imageLabel: String? = null,
    val textFileSource: String? = null,
    val textFileName: String? = null
)

private data class MediaCandidate(
    val start: Int,
    val end: Int,
    val part: ChatResponsePart
)

private val imageMarkdownPattern = Regex(
    """!\[([^\]]*)]\((https?://[^)\s]+|data:image/[^)\s]+|content://[^)\s]+|file://[^)\s]+)\)""",
    RegexOption.IGNORE_CASE
)
private val imageFieldPattern = Regex(
    """(?i)[\"']?(image_url|imageUrl|image|image_data|imageData|image_base64|imageBase64)[\"']?\s*:\s*[\"']([^\"']+)[\"']"""
)
private val nestedImageFieldPattern = Regex(
    """(?i)[\"']?(image_url|imageUrl|image|image_data|imageData)[\"']?\s*:\s*\{\s*[\"']?(?:url|image_url|data_uri|data|base64)[\"']?\s*:\s*[\"']([^\"']+)[\"']"""
)
private val dataImagePattern = Regex(
    """(?i)data:image/[a-z0-9.+-]+(?:;[a-z0-9=.+-]+)*,[a-z0-9_+/=%-]+"""
)
private val markdownLinkPattern = Regex(
    """\[([^\]]+)]\((https?://[^)\s]+|content://[^)\s]+|file://[^)\s]+)\)""",
    RegexOption.IGNORE_CASE
)
private val standaloneUrlPattern = Regex("""(?m)^[\t ]*(https?://[^\s<>"']+)[\t ]*$""")
private val embeddedUrlPattern = Regex("""https?://[^\s<>"')]+""", RegexOption.IGNORE_CASE)
private val imageFileExtensions = setOf("png", "jpg", "jpeg", "webp", "gif", "avif", "bmp", "svg", "heic", "heif")

private val textFileExtensions = setOf(
    "txt", "md", "markdown", "csv", "tsv", "json", "jsonl", "xml", "log", "yaml", "yml",
    "html", "htm", "css", "js", "mjs", "ts", "kt", "kts", "java", "py", "sql", "ini",
    "properties", "sh", "gradle", "toml", "conf", "cfg", "env", "rst", "tex", "c", "h",
    "cpp", "hpp", "rs", "go", "rb", "php", "pl", "bat", "ps1", "swift", "dart"
)

/** Splits recognized media tokens out of assistant text without changing ordinary prose. */
internal fun splitChatResponseMedia(content: String): List<ChatResponsePart> {
    val trimmed = content.trim()
    rawBase64ImageData(trimmed)?.let { source ->
        return listOf(ChatResponsePart(imageSource = source, imageLabel = "Generated image"))
    }

    val candidates = mutableListOf<MediaCandidate>()

    imageMarkdownPattern.findAll(content).forEach { match ->
        val source = match.groupValues[2]
        if (isSupportedImageSource(source)) {
            candidates += MediaCandidate(
                match.range.first,
                match.range.last + 1,
                ChatResponsePart(imageSource = source, imageLabel = match.groupValues[1].ifBlank { "Generated image" })
            )
        }
    }

    imageFieldPattern.findAll(content).forEach { match ->
        val source = imageSourceFromField(match.groupValues[1], match.groupValues[2].trim())
        if (source != null) {
            candidates += MediaCandidate(
                match.range.first,
                match.range.last + 1,
                ChatResponsePart(imageSource = source, imageLabel = "Generated image")
            )
        }
    }

    nestedImageFieldPattern.findAll(content).forEach { match ->
        val source = imageSourceFromField(match.groupValues[1], match.groupValues[2].trim())
        if (source != null) {
            candidates += MediaCandidate(
                match.range.first,
                match.range.last + 1,
                ChatResponsePart(imageSource = source, imageLabel = "Generated image")
            )
        }
    }

    dataImagePattern.findAll(content).forEach { match ->
        candidates += MediaCandidate(
            match.range.first,
            match.range.last + 1,
            ChatResponsePart(imageSource = match.value, imageLabel = "Generated image")
        )
    }

    markdownLinkPattern.findAll(content).forEach { match ->
        val source = match.groupValues[2]
        if (isTextFileLink(source)) {
            candidates += MediaCandidate(
                match.range.first,
                match.range.last + 1,
                ChatResponsePart(textFileSource = source, textFileName = match.groupValues[1].ifBlank { fileNameFromSource(source) })
            )
        }
    }

    embeddedUrlPattern.findAll(content).forEach { match ->
        val source = match.value.trimEnd('.', ',', ';', ':')
        val extension = source.substringBefore('#').substringBefore('?').substringAfterLast('.', "").lowercase()
        if (isSupportedImageSource(source) && (extension in imageFileExtensions || isTextFileLink(source))) {
            val end = match.range.first + match.value.indexOf(source) + source.length
            val part = if (extension in imageFileExtensions) {
                ChatResponsePart(imageSource = source, imageLabel = "Generated image")
            } else {
                ChatResponsePart(textFileSource = source, textFileName = fileNameFromSource(source))
            }
            candidates += MediaCandidate(
                match.range.first,
                end,
                part
            )
        }
    }

    standaloneUrlPattern.findAll(content).forEach { match ->
        val source = match.groupValues[1].trimEnd('.', ',', ';', ':')
        val sourceEnd = match.range.first + match.value.indexOf(source) + source.length
        val part = if (isTextFileLink(source)) {
            ChatResponsePart(textFileSource = source, textFileName = fileNameFromSource(source))
        } else {
            ChatResponsePart(imageSource = source, imageLabel = "Generated image")
        }
        candidates += MediaCandidate(match.range.first, sourceEnd, part)
    }

    if (candidates.isEmpty()) return listOf(ChatResponsePart(text = content))

    val sorted = candidates
        .distinctBy { Triple(it.start, it.end, it.part.imageSource ?: it.part.textFileSource) }
        .sortedWith(compareBy<MediaCandidate> { it.start }.thenByDescending { it.end })
    val result = mutableListOf<ChatResponsePart>()
    val seenMedia = mutableSetOf<String>()
    var cursor = 0

    fun appendText(start: Int, end: Int) {
        if (end <= start) return
        val text = content.substring(start, end).trim()
        if (text.isBlank()) return
        val onlyJsonScaffolding = text.all { it.isWhitespace() || it in "{}[],:" || it == '"' || it == '\'' }
        if (!onlyJsonScaffolding) result += ChatResponsePart(text = text)
    }

    sorted.forEach { candidate ->
        if (candidate.start < cursor) return@forEach
        appendText(cursor, candidate.start)
        val source = candidate.part.imageSource ?: candidate.part.textFileSource
        if (source == null || seenMedia.add(normalizeChatMediaSource(source))) result += candidate.part
        cursor = candidate.end
    }
    appendText(cursor, content.length)
    return result.ifEmpty { listOf(ChatResponsePart(text = content)) }
}

internal fun normalizeChatMediaSource(source: String): String {
    val value = source.trim()
    if (value.startsWith("data:image/", ignoreCase = true)) {
        val comma = value.indexOf(',')
        if (comma > 0) {
            val header = value.substring(0, comma).lowercase()
            val payload = value.substring(comma + 1).filterNot(Char::isWhitespace)
            return "$header,$payload"
        }
    }
    return value
}

internal fun isTextFileLink(source: String): Boolean {
    val path = source.substringBefore('#').substringBefore('?').trimEnd('/')
    val extension = path.substringAfterLast('.', "").lowercase()
    return extension in textFileExtensions
}

internal fun isSupportedImageSource(source: String): Boolean {
    val value = source.trim()
    return value.startsWith("https://", true) || value.startsWith("http://", true) ||
        value.startsWith("data:image/", true) || value.startsWith("content://", true) ||
        value.startsWith("file://", true)
}

private fun imageSourceFromField(fieldName: String, rawSource: String): String? {
    if (isSupportedImageSource(rawSource)) return rawSource
    if (fieldName.contains("base64", ignoreCase = true) || fieldName.contains("data", ignoreCase = true) ||
        fieldName.equals("image", ignoreCase = true)
    ) return rawBase64ImageData(rawSource)
    return null
}

private fun rawBase64ImageData(value: String): String? {
    if (value.length !in 128..42_000_000 || !value.matches(Regex("[A-Za-z0-9+/=\\r\\n]+"))) return null
    val normalized = value.filterNot(Char::isWhitespace)
    val mime = when {
        normalized.startsWith("iVBORw0KGgo") -> "image/png"
        normalized.startsWith("/9j/") -> "image/jpeg"
        normalized.startsWith("R0lGOD") -> "image/gif"
        normalized.startsWith("UklGR") -> "image/webp"
        else -> return null
    }
    return "data:$mime;base64,$normalized"
}

private fun fileNameFromSource(source: String): String {
    val clean = source.substringBefore('?').substringBefore('#').trimEnd('/')
    val candidate = clean.substringAfterLast('/').ifBlank { "text-file" }
    return candidate.take(120)
}
