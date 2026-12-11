package com.natormail.app.core.common

/**
 * Pure-Kotlin HTML-to-plain-text converter mirroring emailnator.py html_to_text().
 * Safe to run in JVM unit tests without Android framework dependencies.
 */
object HtmlCleaner {
    private val SCRIPT_STYLE_HEAD_REGEX = Regex(
        pattern = "<(script|style|head)[^>]*>.*?</\\1>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val BLOCK_BREAK_REGEX = Regex(
        pattern = "<\\s*(br|/p|/div|/li|/tr|/h[1-6])[^>]*>",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val TAG_REGEX = Regex(
        pattern = "<[^>]+>",
        options = setOf(RegexOption.DOT_MATCHES_ALL),
    )
    private val HORIZONTAL_WS_REGEX = Regex("[ \\t\\u000C\\u000B]+")
    private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")
    private val NUMERIC_ENTITY_REGEX = Regex("&#(x?[0-9a-fA-F]+);")

    private val NAMED_ENTITIES: Map<String, String> = mapOf(
        "&nbsp;" to " ",
        "&amp;" to "&",
        "&lt;" to "<",
        "&gt;" to ">",
        "&quot;" to "\"",
        "&apos;" to "'",
        "&#39;" to "'",
        "&mdash;" to "\u2014",
        "&ndash;" to "\u2013",
        "&copy;" to "\u00A9",
        "&reg;" to "\u00AE",
        "&bull;" to "\u2022",
        "&hellip;" to "\u2026",
    )

    fun htmlToText(markup: String?): String {
        if (markup.isNullOrBlank()) return ""
        var text = SCRIPT_STYLE_HEAD_REGEX.replace(markup, " ")
        text = BLOCK_BREAK_REGEX.replace(text, "\n")
        text = TAG_REGEX.replace(text, "")
        text = unescapeHtmlEntities(text)
        text = text.replace("\r\n", "\n").replace("\r", "\n")
        text = HORIZONTAL_WS_REGEX.replace(text, " ")
        text = text.split("\n").joinToString("\n") { it.trim() }
        return MULTI_NEWLINE_REGEX.replace(text, "\n\n").trim()
    }

    internal fun unescapeHtmlEntities(input: String): String {
        var result = NUMERIC_ENTITY_REGEX.replace(input) { match ->
            val raw = match.groupValues[1]
            val codePoint = if (raw.startsWith("x", ignoreCase = true)) {
                raw.substring(1).toIntOrNull(16)
            } else {
                raw.toIntOrNull(10)
            }
            if (codePoint != null && Character.isValidCodePoint(codePoint)) {
                String(Character.toChars(codePoint))
            } else {
                match.value
            }
        }
        // Replace named entities last (&amp; applied at the end to prevent double-unescaping)
        for ((entity, replacement) in NAMED_ENTITIES) {
            if (entity != "&amp;") {
                result = result.replace(entity, replacement, ignoreCase = true)
            }
        }
        result = result.replace("&amp;", "&", ignoreCase = true)
        return result
    }
}
