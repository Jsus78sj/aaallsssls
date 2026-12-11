package com.natormail.app.data.remote

import com.natormail.app.core.common.Clock
import com.natormail.app.core.common.HtmlCleaner
import com.natormail.app.core.common.OtpExtractor
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.EmailType
import com.natormail.app.core.model.Message
import com.natormail.app.core.model.MessageDetail
import com.natormail.app.core.model.UserPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

interface EmailnatorApi {
    suspend fun generateEmail(
        baseUrl: String,
        types: List<EmailType>,
        sessionCookie: String?,
    ): AppResult<Address>

    suspend fun generateBulk(
        baseUrl: String,
        count: Int,
        types: List<EmailType>,
        sessionCookie: String?,
    ): AppResult<List<Address>>

    suspend fun messageList(
        baseUrl: String,
        email: String,
        limit: Int = 20,
        includeAds: Boolean = false,
        includeLocked: Boolean = true,
        sessionCookie: String? = null,
    ): AppResult<List<Message>>

    suspend fun getMessage(
        baseUrl: String,
        messageId: String,
        email: String = "",
        sessionCookie: String? = null,
    ): AppResult<MessageDetail>

    suspend fun deleteMessage(
        baseUrl: String,
        messageId: String,
        sessionCookie: String? = null,
    ): AppResult<Boolean>

    suspend fun extendEmail(
        baseUrl: String,
        email: String,
        sessionCookie: String? = null,
    ): AppResult<Boolean>
}

class EmailnatorApiClient(
    private val callFactory: Call.Factory,
    private val json: Json,
    private val cookieStore: EmailnatorCookieStore = EmailnatorCookieStore(),
    private val clock: Clock = Clock.System,
    private val maxRetries: Int = DEFAULT_RETRIES,
    private val initialBackoffMs: Long = DEFAULT_BACKOFF_MS,
    private val sleeper: suspend (Long) -> Unit = { delay(it) },
) : EmailnatorApi {

    override suspend fun generateEmail(
        baseUrl: String,
        types: List<EmailType>,
        sessionCookie: String?,
    ): AppResult<Address> {
        val ids = normaliseTypeIds(types)
        val body = json.encodeToString(GenerateEmailRequestDto(ids = ids))
        return executeJsonRequest(
            baseUrl = baseUrl,
            pathSegments = listOf("api", "generate-email"),
            method = "POST",
            jsonBody = body,
            sessionCookie = sessionCookie,
        ) { raw ->
            val dto = json.decodeFromString<AddressDto>(raw)
            val email = dto.email?.takeIf { it.isNotBlank() }
                ?: return@executeJsonRequest AppResult.Failure(
                    AppError.ApiError("API response missing email address"),
                )
            AppResult.Success(
                Address(
                    email = email,
                    type = dto.type ?: "PUBLIC",
                    emailType = EmailType.fromId(dto.emailTypeId),
                    isTenMinute = false,
                    createdAtEpochMs = clock.nowEpochMs(),
                ),
            )
        }
    }

    override suspend fun generateBulk(
        baseUrl: String,
        count: Int,
        types: List<EmailType>,
        sessionCookie: String?,
    ): AppResult<List<Address>> {
        val safeCount = count.coerceIn(1, 100)
        val ids = normaliseTypeIds(types)
        val body = json.encodeToString(GenerateBulkRequestDto(ids = ids, count = safeCount))
        return executeJsonRequest(
            baseUrl = baseUrl,
            pathSegments = listOf("api", "generate-bulk-email"),
            method = "POST",
            jsonBody = body,
            sessionCookie = sessionCookie,
        ) { raw ->
            val dto = json.decodeFromString<BulkAddressesResponseDto>(raw)
            val now = clock.nowEpochMs()
            val list = dto.results.mapNotNull { item ->
                val email = item.email?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                Address(
                    email = email,
                    type = item.type ?: "PUBLIC",
                    emailType = EmailType.fromId(item.emailTypeId),
                    isTenMinute = false,
                    createdAtEpochMs = now,
                )
            }
            AppResult.Success(list)
        }
    }

    override suspend fun messageList(
        baseUrl: String,
        email: String,
        limit: Int,
        includeAds: Boolean,
        includeLocked: Boolean,
        sessionCookie: String?,
    ): AppResult<List<Message>> {
        val body = json.encodeToString(MessageListRequestDto(email = email, limit = limit))
        return executeJsonRequest(
            baseUrl = baseUrl,
            pathSegments = listOf("api", "message-list"),
            method = "POST",
            jsonBody = body,
            sessionCookie = sessionCookie,
        ) { raw ->
            val dto = json.decodeFromString<MessageListResponseDto>(raw)
            val nowSec = clock.nowEpochSec()
            val mapped = dto.messages.mapNotNull { m ->
                val mid = (m.id ?: m.messageIdAlt)?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val ts = m.timestamp
                val locked = (m.locked == true) ||
                    (ts != null && (nowSec - ts) > UserPreferences.LOCKED_AFTER_SECONDS)
                val isAd = mid == UserPreferences.AD_MESSAGE_ID
                val subject = m.subject.orEmpty()
                Message(
                    id = mid,
                    email = email,
                    from = m.from.orEmpty(),
                    subject = subject,
                    timestampEpochSec = ts,
                    timeAgo = m.timeAgo ?: m.time.orEmpty(),
                    isLocked = locked,
                    isAd = isAd,
                    extractedCodes = OtpExtractor.extractCodes(subject),
                    isBodyCached = false,
                )
            }.filter { msg ->
                (includeAds || !msg.isAd) && (includeLocked || !msg.isLocked)
            }
            AppResult.Success(mapped)
        }
    }

    override suspend fun getMessage(
        baseUrl: String,
        messageId: String,
        email: String,
        sessionCookie: String?,
    ): AppResult<MessageDetail> {
        return executeJsonRequest(
            baseUrl = baseUrl,
            pathSegments = listOf("api", "message", messageId),
            method = "GET",
            jsonBody = null,
            sessionCookie = sessionCookie,
        ) { raw ->
            val dto = json.decodeFromString<MessageDetailDto>(raw)
            val html = dto.content.orEmpty()
            val plain = HtmlCleaner.htmlToText(html)
            val subject = dto.subject.orEmpty()
            val codes = OtpExtractor.extractCodes("$subject\n$plain")
            AppResult.Success(
                MessageDetail(
                    id = dto.id?.takeIf { it.isNotBlank() } ?: messageId,
                    email = email,
                    from = dto.from.orEmpty(),
                    subject = subject,
                    dateEpochSec = dto.date,
                    htmlContent = html,
                    plainText = plain,
                    hasAttachments = dto.hasAttachments == true,
                    codes = codes,
                    isFromCache = false,
                ),
            )
        }
    }

    override suspend fun deleteMessage(
        baseUrl: String,
        messageId: String,
        sessionCookie: String?,
    ): AppResult<Boolean> {
        return executeJsonRequest(
            baseUrl = baseUrl,
            pathSegments = listOf("api", "delete-message", messageId),
            method = "DELETE",
            jsonBody = null,
            sessionCookie = sessionCookie,
        ) { raw ->
            val dto = json.decodeFromString<StatusResponseDto>(raw)
            val deleted = dto.success ?: (dto.status == "success")
            AppResult.Success(deleted)
        }
    }

    override suspend fun extendEmail(
        baseUrl: String,
        email: String,
        sessionCookie: String?,
    ): AppResult<Boolean> {
        val body = json.encodeToString(ExtendEmailRequestDto(email = email))
        return executeJsonRequest(
            baseUrl = baseUrl,
            pathSegments = listOf("api", "extend-email"),
            method = "POST",
            jsonBody = body,
            sessionCookie = sessionCookie,
        ) { raw ->
            val dto = json.decodeFromString<StatusResponseDto>(raw)
            AppResult.Success(dto.status == "success")
        }
    }

    private suspend fun <T> executeJsonRequest(
        baseUrl: String,
        pathSegments: List<String>,
        method: String,
        jsonBody: String?,
        sessionCookie: String?,
        decoder: (String) -> AppResult<T>,
    ): AppResult<T> {
        val cleanRoot = baseUrl.trim().trimEnd('/').ifBlank { UserPreferences.DEFAULT_BASE_URL }
        val rootUrl = cleanRoot.toHttpUrlOrNull()
            ?: return AppResult.Failure(AppError.ApiError("Invalid Base URL: $cleanRoot"))

        val urlBuilder = rootUrl.newBuilder()
        pathSegments.forEach { segment -> urlBuilder.addPathSegment(segment) }
        val fullUrl = urlBuilder.build()

        var lastError: AppError = AppError.NetworkError("Request failed")

        for (attempt in 0..maxRetries) {
            val reqBuilder = Request.Builder()
                .url(fullUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json")
                .header("Origin", cleanRoot)
                .header("Referer", "$cleanRoot/")
                .header("Accept-Language", "en-US,en;q=0.9")

            // Do NOT manually add Accept-Encoding: gzip; OkHttp BridgeInterceptor handles gzip transparently.
            val cookieHeader = cookieStore.buildCookieHeader(sessionCookie)
            if (cookieHeader != null) {
                reqBuilder.header("Cookie", cookieHeader)
            }

            when (method) {
                "POST" -> {
                    val payload = (jsonBody ?: "{}").toRequestBody(JSON_MEDIA_TYPE)
                    reqBuilder.post(payload)
                }
                "DELETE" -> reqBuilder.delete()
                else -> reqBuilder.get()
            }

            try {
                val response = callFactory.newCall(reqBuilder.build()).execute()
                response.use { resp ->
                    cookieStore.storeFromHeaders(resp.headers)
                    val code = resp.code
                    val rawText = resp.body?.string().orEmpty().trim()

                    if (!resp.isSuccessful) {
                        val parsedMessage = extractErrorMessage(rawText)
                            ?: "HTTP $code for $method ${fullUrl.encodedPath}"
                        if (code in RETRYABLE_HTTP_CODES && attempt < maxRetries) {
                            lastError = AppError.RateLimited(parsedMessage, code)
                            sleeper(backoffDelayMs(attempt))
                            return@use
                        }
                        return when {
                            code == 404 -> AppResult.Failure(AppError.MessageNotFound(parsedMessage, code))
                            code in RETRYABLE_HTTP_CODES -> AppResult.Failure(AppError.RateLimited(parsedMessage, code))
                            else -> AppResult.Failure(AppError.ApiError(parsedMessage, code))
                        }
                    }

                    if (rawText.isEmpty()) {
                        return decoder("{\"status\":\"success\"}")
                    }

                    val element: JsonElement = try {
                        json.parseToJsonElement(rawText)
                    } catch (e: SerializationException) {
                        val snippet = rawText.take(120).replace("\n", " ")
                        return AppResult.Failure(
                            AppError.ChallengeOrNonJson(
                                message = "Non-JSON response (blocked or challenge page?)",
                                statusCode = code,
                                snippet = snippet,
                            ),
                        )
                    }

                    if (element is JsonObject && element["status"]?.jsonPrimitive?.contentOrNull == "error") {
                        val msg = element["message"]?.jsonPrimitive?.contentOrNull
                            ?: element["error"]?.jsonPrimitive?.contentOrNull
                            ?: "API error"
                        return AppResult.Failure(AppError.ApiError(msg, code))
                    }

                    return try {
                        decoder(rawText)
                    } catch (e: SerializationException) {
                        AppResult.Failure(AppError.ApiError("Malformed API payload: ${e.message}", code))
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (ioe: IOException) {
                lastError = AppError.NetworkError("Network error: ${ioe.message ?: "timeout"}")
                if (attempt < maxRetries) {
                    sleeper(backoffDelayMs(attempt))
                    continue
                }
                return AppResult.Failure(lastError)
            }
        }

        return AppResult.Failure(lastError)
    }

    private fun extractErrorMessage(rawText: String): String? {
        if (rawText.isBlank()) return null
        return runCatching {
            val obj = json.parseToJsonElement(rawText) as? JsonObject ?: return null
            obj["message"]?.jsonPrimitive?.contentOrNull
                ?: obj["error"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }

    private fun backoffDelayMs(attempt: Int): Long = initialBackoffMs * (1L shl attempt)

    private fun normaliseTypeIds(types: List<EmailType>): List<Int> {
        val ids = types.map { it.id }.distinct()
        return ids.ifEmpty { listOf(EmailType.PLUS_GMAIL.id) }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val DEFAULT_RETRIES = 3
        private const val DEFAULT_BACKOFF_MS = 1_200L
        private val RETRYABLE_HTTP_CODES = setOf(408, 425, 429, 500, 502, 503, 504)
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    }
}
