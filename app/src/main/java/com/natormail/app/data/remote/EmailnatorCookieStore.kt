package com.natormail.app.data.remote

import okhttp3.Headers
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe cookie store mirroring emailnator.py's Set-Cookie storage across
 * both success and error HTTP responses, merged cleanly with an optional manual
 * Session Cookie from Settings.
 */
class EmailnatorCookieStore {
    private val cookies = ConcurrentHashMap<String, String>()

    fun storeFromHeaders(headers: Headers) {
        for (raw in headers.values("Set-Cookie")) {
            val pair = raw.substringBefore(';')
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val key = pair.substring(0, idx).trim()
                val value = pair.substring(idx + 1).trim()
                if (key.isNotEmpty()) {
                    cookies[key] = value
                }
            }
        }
    }

    fun buildCookieHeader(manualCookie: String?): String? {
        val merged = LinkedHashMap<String, String>()

        if (!manualCookie.isNullOrBlank()) {
            for (part in manualCookie.split(';')) {
                val idx = part.indexOf('=')
                if (idx > 0) {
                    val key = part.substring(0, idx).trim()
                    val value = part.substring(idx + 1).trim()
                    if (key.isNotEmpty()) {
                        merged[key] = value
                    }
                }
            }
        }

        for ((k, v) in cookies) {
            merged[k] = v
        }

        if (merged.isEmpty()) return null
        return merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    fun clear() {
        cookies.clear()
    }
}
