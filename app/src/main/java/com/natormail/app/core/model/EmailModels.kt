package com.natormail.app.core.model

data class Address(
    val email: String,
    val type: String = "PUBLIC",
    val emailType: EmailType? = null,
    val isTenMinute: Boolean = false,
    val expiresAtEpochMs: Long? = null,
    val createdAtEpochMs: Long = 0L,
    val lastCheckedAtEpochMs: Long? = null,
    val isActive: Boolean = false,
)

data class Message(
    val id: String,
    val email: String,
    val from: String,
    val subject: String,
    val timestampEpochSec: Long? = null,
    val timeAgo: String = "",
    val isLocked: Boolean = false,
    val isAd: Boolean = false,
    val extractedCodes: List<String> = emptyList(),
    val isBodyCached: Boolean = false,
)

data class MessageDetail(
    val id: String,
    val email: String = "",
    val from: String,
    val subject: String,
    val dateEpochSec: Long? = null,
    val htmlContent: String,
    val plainText: String,
    val hasAttachments: Boolean = false,
    val codes: List<String> = emptyList(),
    val isFromCache: Boolean = false,
)

data class PingResult(
    val baseUrl: String,
    val latencyMs: Long,
    val sampleAddress: String,
    val sampleInboxSize: Int,
)

data class CleanInboxResult(
    val deletedCount: Int,
    val targetCount: Int,
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class UserPreferences(
    val baseUrl: String = DEFAULT_BASE_URL,
    val pollIntervalSec: Int = DEFAULT_POLL_INTERVAL_SEC,
    val includeAds: Boolean = false,
    val unlockedOnly: Boolean = false,
    val preferEmptyInbox: Boolean = true,
    val sessionCookie: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
) {
    companion object {
        const val DEFAULT_BASE_URL = "https://www.emailnator.com"
        const val TEN_MINUTE_DOMAIN = "tmpnator.live"
        const val FALLBACK_INBOX_DOMAIN = "smartnator.com"
        const val DEFAULT_POLL_INTERVAL_SEC = 10
        const val TEN_MINUTE_TTL_MS = 600_000L
        const val LOCKED_AFTER_SECONDS = 86_400L
        const val AD_MESSAGE_ID = "ADSVPN"
    }
}
