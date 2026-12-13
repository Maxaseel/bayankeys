package com.example.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import java.net.URI

private const val LINK_ANNOTATION = "chat-url"

/** Link metadata used by the chat renderer and kept independent from Android intents. */
object ChatLinkParser {
    private val markdownLink = Regex("\\[([^]\\n]+)]\\(([^)\\s]+)\\)")
    private val plainLink = Regex(
        "(?i)(?<![\\w/@])((?:https?://|www\\.)[^\\s<>\\[\\]()]+|(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,}(?:/[^\\s<>\\[\\]()]+)?)"
    )
    private val trailingPunctuation = Regex("[.,!?;:،؛。！？]+$")

    fun normalize(raw: String): String {
        val compact = raw.trim()
        if (compact.isBlank() || compact.any(Char::isWhitespace)) return ""
        val withoutPunctuation = compact.trimEnd(')', ']', '}', '»', '،', '؛', '.', ',', '!', '?', ':', ';')
        val candidate = if (withoutPunctuation.startsWith("http://", ignoreCase = true) ||
            withoutPunctuation.startsWith("https://", ignoreCase = true)
        ) withoutPunctuation else "https://$withoutPunctuation"
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return ""
        if (uri.scheme?.lowercase() !in setOf("http", "https") || uri.host.isNullOrBlank()) return ""
        return uri.toASCIIString()
    }

    fun annotationTag(): String = LINK_ANNOTATION

    /** Builds inline Markdown text and annotates both Markdown and plain URLs. */
    fun inlineMarkdown(source: String): AnnotatedString = buildAnnotatedString {
        var cursor = 0
        val inlineCodeRanges = Regex("`[^`]*`").findAll(source).map { it.range }.toList()
        fun isInsideInlineCode(index: Int) = inlineCodeRanges.any { index in it }
        val matches = (markdownLink.findAll(source)
            .filterNot { isInsideInlineCode(it.range.first) }
            .map { Match(it.range.first, it.range.last + 1, it.groupValues[1], it.groupValues[2]) } +
            plainLink.findAll(source).map { match ->
                val trimmed = trailingPunctuation.replace(match.value, "")
                Match(match.range.first, match.range.first + trimmed.length, trimmed, trimmed)
            }.filterNot { isInsideInlineCode(it.start) })
            .filter { it.start >= cursor }
            .sortedWith(compareBy<Match> { it.start }.thenByDescending { it.end })

        for (match in matches) {
            if (match.start < cursor) continue
            appendStyledMarkdown(source.substring(cursor, match.start))
            val visible = match.label
            val destination = normalize(match.destination)
            if (destination.isBlank()) {
                appendStyledMarkdown(visible)
            } else {
                pushStringAnnotation(LINK_ANNOTATION, destination)
                withStyle(SpanStyle(color = Color(0xFF3F67C5), textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)) {
                    append(visible)
                }
                pop()
            }
            cursor = match.end
        }
        appendStyledMarkdown(source.substring(cursor))
    }

    private fun AnnotatedString.Builder.appendStyledMarkdown(value: String) {
        val regex = Regex("(\\*\\*.+?\\*\\*|`[^`]+`|\\*[^*]+\\*)")
        var position = 0
        regex.findAll(value).forEach { match ->
            append(value.substring(position, match.range.first))
            when {
                match.value.startsWith("**") -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(match.value.drop(2).dropLast(2))
                }
                match.value.startsWith("`") -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x223F51B5))) {
                    append(match.value.drop(1).dropLast(1))
                }
                else -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(match.value.drop(1).dropLast(1))
                }
            }
            position = match.range.last + 1
        }
        append(value.substring(position))
    }

    private data class Match(val start: Int, val end: Int, val label: String, val destination: String)
}
