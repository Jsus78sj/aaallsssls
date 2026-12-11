package com.natormail.app.core.model

/**
 * Supported Emailnator address styles mirroring emailnator.py EmailType.
 */
enum class EmailType(val id: Int, val apiKey: String) {
    DOMAIN(id = 1, apiKey = "domain"),
    PLUS_GMAIL(id = 2, apiKey = "plusGmail"),
    DOT_GMAIL(id = 3, apiKey = "dotGmail"),
    GOOGLEMAIL(id = 8, apiKey = "googleMail");

    companion object {
        val ALL: List<EmailType> = entries.toList()

        fun fromId(id: Int?): EmailType? = entries.firstOrNull { it.id == id }

        fun fromName(name: String): EmailType {
            val key = name.trim().lowercase().replace("-", "_").replace(" ", "_")
            return when (key) {
                "domain", "custom", "1" -> DOMAIN
                "plusgmail", "plus_gmail", "plus", "gmail_plus", "2" -> PLUS_GMAIL
                "dotgmail", "dot_gmail", "dot", "gmail_dot", "3" -> DOT_GMAIL
                "googlemail", "google_mail", "google", "8" -> GOOGLEMAIL
                else -> throw IllegalArgumentException("Unknown email type: $name")
            }
        }
    }
}
