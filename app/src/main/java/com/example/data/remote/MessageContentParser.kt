package com.example.data.remote

import org.json.JSONArray
import org.json.JSONObject

/** Converts provider message content into displayable text without changing ordinary strings. */
internal fun normalizeApiMessageContent(content: Any?): String = when (content) {
    null, JSONObject.NULL -> ""
    is String -> parseStructuredString(content) ?: content
    is JSONArray, is JSONObject -> extractStructuredText(content).orEmpty()
    else -> content.toString()
}

private fun parseStructuredString(raw: String): String? {
    return parseStructuredValue(raw.trim())?.let(::extractStructuredText)
}

private fun parseStructuredValue(candidate: String, keys: Regex = structuredContentKey): Any? {
    if (!(candidate.startsWith("[") || candidate.startsWith("{"))) return null
    if (!keys.containsMatchIn(candidate)) return null
    return parseJsonValue(candidate) ?: pythonLikeToJson(candidate)?.let(::parseJsonValue)
}

private fun parseJsonValue(value: String): Any? = runCatching {
    if (value.trimStart().startsWith("[")) JSONArray(value) else JSONObject(value)
}.getOrNull()

private fun extractStructuredText(value: Any?): String? = when (value) {
    is JSONArray -> {
        val segments = (0 until value.length()).mapNotNull { index -> extractStructuredText(value.opt(index)) }
        segments.takeIf { it.isNotEmpty() }?.joinToString(separator = "")
    }
    is JSONObject -> {
        // OpenAI-compatible reasoning models may return both `content` (the answer)
        // and `reasoning_content` (private analysis) on the same message. Prefer the
        // explicit content field so analysis is never mistaken for the user-facing reply.
        if (value.has("content")) {
            val content = extractStructuredText(value.opt("content")).orEmpty()
            val media = extractImagePayload(value).orEmpty()
            (content + media).takeIf { it.isNotEmpty() }
        } else {
            val contentKeys = listOf("text", "thinking", "reasoning_content", "reasoning")
            val direct = contentKeys
                .filter { value.has(it) && !value.isNull(it) }
                .mapNotNull { key -> extractStructuredText(value.opt(key)) }
            val nested = if (direct.isEmpty()) {
                listOf("content", "parts", "blocks", "items", "images")
                    .asSequence()
                    .filter { value.has(it) && !value.isNull(it) }
                    .mapNotNull { key -> extractStructuredText(value.opt(key)) }
                    .firstOrNull()
            } else null
            val media = extractImagePayload(value)
            listOfNotNull(direct.takeIf { it.isNotEmpty() }?.joinToString(separator = ""), nested, media)
                .joinToString(separator = "")
                .takeIf { it.isNotEmpty() }
        }
    }
    is String -> value
    else -> null
}

private fun extractImagePayload(value: JSONObject): String? {
    val standardKeys = listOf("image_url", "imageUrl", "image", "image_data", "imageData", "image_base64", "imageBase64", "inlineData", "inline_data")
    val keys = standardKeys + if (value.optString("type").equals("image", true)) listOf("source") else emptyList()
    for (key in keys) {
        if (!value.has(key) || value.isNull(key)) continue
        val raw = value.opt(key)
        val source = when (raw) {
            is String -> raw
            is JSONObject -> {
                val nested = listOf("url", "image_url", "data_uri", "data", "base64")
                    .firstNotNullOfOrNull { name -> raw.optString(name).takeIf(String::isNotBlank) }
                    ?: continue
                val mime = raw.optString("mime_type").takeIf(String::isNotBlank)
                    ?: raw.optString("media_type").takeIf(String::isNotBlank)
                    ?: raw.optString("mimeType").takeIf(String::isNotBlank)
                if (nested.startsWith("data:image/", true) || nested.startsWith("http://", true) || nested.startsWith("https://", true)) nested
                else if (mime?.startsWith("image/", true) == true) "data:$mime;base64,$nested"
                else nested
            }
            else -> continue
        }.trim()
        val normalized = when {
            source.startsWith("http://", true) || source.startsWith("https://", true) || source.startsWith("data:image/", true) -> source
            else -> base64ImageDataUri(source) ?: continue
        }
        return "\n![Generated image]($normalized)\n"
    }
    return null
}

private fun base64ImageDataUri(value: String): String? {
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

/** Converts Python-style single-quoted dict/list strings into JSON for the platform parser. */
private fun pythonLikeToJson(value: String): String? {
    val output = StringBuilder(value.length + 16)
    var quote: Char? = null
    var escaped = false

    for (char in value) {
        when (quote) {
            '"' -> {
                output.append(char)
                if (escaped) escaped = false
                else if (char == '\\') escaped = true
                else if (char == '"') quote = null
            }
            '\'' -> {
                if (escaped) {
                    when (char) {
                        '\\' -> output.append("\\\\")
                        '\'' -> output.append('\'')
                        '"' -> output.append("\\\"")
                        'n', 'r', 't', 'b', 'f', '/' -> output.append('\\').append(char)
                        else -> output.append("\\\\").append(char)
                    }
                    escaped = false
                } else when (char) {
                    '\\' -> escaped = true
                    '\'' -> {
                        output.append('"')
                        quote = null
                    }
                    '"' -> output.append("\\\"")
                    '\n' -> output.append("\\n")
                    '\r' -> output.append("\\r")
                    '\t' -> output.append("\\t")
                    else -> output.append(char)
                }
            }
            else -> when (char) {
                '"' -> {
                    quote = '"'
                    output.append(char)
                }
                '\'' -> {
                    quote = '\''
                    output.append('"')
                }
                else -> output.append(char)
            }
        }
    }
    if (quote == '\'' || escaped) return null
    return output.toString()
}

private val structuredContentKey = Regex(
    """['"](?:text|thinking|reasoning|reasoning_content|image_url|imageUrl|image|image_data|imageData|image_base64|imageBase64|inlineData|inline_data|source)['"]\s*:"""
)

private val chatStructuredContentKey = Regex(
    structuredContentKey.pattern + """|['"](?:content|parts|blocks|items|analysis|reasoning_details|images)['"]\s*:"""
)

/** Chat keeps provider-supplied reasoning apart from visible content at the API boundary. */
internal data class ProviderChatContent(val answer: String = "", val reasoning: String = "")

internal fun parseProviderChatContent(content: Any?): ProviderChatContent = when (content) {
    is String -> {
        val candidate = content.trim()
        val structured = if (candidate.startsWith("[") || candidate.startsWith("{")) {
            parseStructuredValue(candidate, chatStructuredContentKey)
        } else null
        structured?.let(::parseProviderChatContent) ?: ProviderChatContent(answer = content)
    }
    is JSONArray -> {
        val answers = StringBuilder()
        val thoughts = StringBuilder()
        for (index in 0 until content.length()) {
            val part = parseProviderChatContent(content.opt(index))
            answers.append(part.answer)
            thoughts.append(part.reasoning)
        }
        ProviderChatContent(answers.toString(), thoughts.toString())
    }
    is JSONObject -> {
        val type = content.optString("type").lowercase(java.util.Locale.ROOT)
        val explicitReasoning = sequenceOf("reasoning_content", "reasoning", "thinking", "analysis")
            .map { normalizeApiMessageContent(content.opt(it)) }
            .firstOrNull { it.isNotEmpty() }
            ?: parseProviderChatContent(content.optJSONArray("reasoning_details")).reasoning
        when {
            type == "redacted_thinking" || type == "reasoning.encrypted" -> ProviderChatContent()
            content.optBoolean("thought") || type in reasoningBlockTypes ->
                ProviderChatContent(reasoning = explicitReasoning.ifEmpty {
                    normalizeApiMessageContent(content.opt("text"))
                }.ifEmpty { normalizeApiMessageContent(content.opt("content")) })
            else -> {
                val nested = sequenceOf("content", "parts", "blocks", "items", "images")
                    .firstOrNull(content::has)
                val parts = nested?.let { parseProviderChatContent(content.opt(it)) }
                    ?: ProviderChatContent(answer = normalizeApiMessageContent(content.opt("text")))
                ProviderChatContent(
                    answer = parts.answer + extractImagePayload(content).orEmpty(),
                    reasoning = explicitReasoning.ifEmpty { parts.reasoning }
                )
            }
        }
    }
    else -> ProviderChatContent()
}

private val reasoningBlockTypes = setOf(
    "analysis", "thinking", "reasoning", "reasoning_text", "reasoning.text", "reasoning.summary"
)
