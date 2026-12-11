package com.natormail.app.core.common

/**
 * Extracts 4–8 digit verification codes (OTP/PIN/token) with Arabic and English keyword priority,
 * matching emailnator.py extract_codes().
 */
object OtpExtractor {
    private val DIGITS_REGEX = Regex("(?<![\\d.])\\d{4,8}(?![\\d.])")
    private val STANDALONE_DIGITS_REGEX = Regex("^\\d{4,8}$")
    private val CODE_NEAR_KEYWORD_REGEX = Regex(
        pattern = "[^\\n]{0,60}?(?:code|otp|pin|token|passcode|\\u0643\\u0648\\u062f|\\u0631\\u0645\\u0632)[^\\n]{0,12}?(\\d{4,8})",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val LINE_TRIM_CHARS = charArrayOf(':', '.', '[', ']', '(', ')', '#', '-', ' ', '\t')

    fun extractCodes(text: String?, maxResults: Int = 5): List<String> {
        if (text.isNullOrBlank() || maxResults <= 0) return emptyList()

        val found = LinkedHashSet<String>()

        // 1. Keyword-adjacent codes (Arabic + English)
        for (match in CODE_NEAR_KEYWORD_REGEX.findAll(text)) {
            found.add(match.groupValues[1])
        }

        // 2. Standalone 4–8 digit lines
        for (line in text.lineSequence()) {
            val candidate = line.trim().trim(*LINE_TRIM_CHARS)
            if (STANDALONE_DIGITS_REGEX.matches(candidate)) {
                found.add(candidate)
            }
        }

        // 3. Fallback: any isolated 4–8 digit sequence
        if (found.isEmpty()) {
            for (match in DIGITS_REGEX.findAll(text)) {
                found.add(match.value)
            }
        }

        return found.take(maxResults)
    }
}
