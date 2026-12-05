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
    val candidate = raw.trim()
    if (!(candidate.startsWith("[") || candidate.startsWith("{"))) return null
    if (!Regex("['\"](?:text|thinking|reasoning|reasoning_content)['\"]\\s*:").containsMatchIn(candidate)) return null

    val parsed = parseJsonValue(candidate) ?: pythonLikeToJson(candidate)?.let(::parseJsonValue) ?: return null
    return extractStructuredText(parsed)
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
        val contentKeys = listOf("text", "thinking", "reasoning_content", "reasoning")
        val direct = contentKeys
            .filter { value.has(it) && !value.isNull(it) }
            .mapNotNull { key -> extractStructuredText(value.opt(key)) }
        if (direct.isNotEmpty()) {
            direct.joinToString(separator = "")
        } else {
            listOf("content", "parts", "blocks", "items")
                .asSequence()
                .filter { value.has(it) && !value.isNull(it) }
                .mapNotNull { key -> extractStructuredText(value.opt(key)) }
                .firstOrNull()
        }
    }
    is String -> value
    else -> null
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
