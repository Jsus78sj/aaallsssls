package com.natormail.app.data.remote

import com.google.common.truth.Truth.assertThat
import com.natormail.app.core.common.Clock
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.EmailType
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Timeout
import org.junit.Test
import java.io.IOException

class EmailnatorApiClientTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun generateEmail_capturesSetCookieAndForwardsOnNextRequest() = runTest {
        val recordedRequests = mutableListOf<Request>()
        val responses = ArrayDeque<Response>()

        val callFactory = FakeCallFactory { request ->
            recordedRequests.add(request)
            responses.removeFirst()
        }

        val api = EmailnatorApiClient(
            callFactory = callFactory,
            json = json,
            clock = Clock { 1_700_000_000_000L },
            sleeper = {},
        )

        responses.add(
            buildResponse(
                url = "https://www.emailnator.com/api/generate-email",
                code = 200,
                body = "{\"email\":\"test+1@gmail.com\",\"type\":\"PUBLIC\",\"email_type_id\":2}",
                setCookie = "XSRF-TOKEN=abc123; Path=/; HttpOnly",
            ),
        )
        responses.add(
            buildResponse(
                url = "https://www.emailnator.com/api/message-list",
                code = 200,
                body = "{\"messages\":[" +
                    "{\"id\":\"ADSVPN\",\"from\":\"Ad\",\"subject\":\"Promo\",\"timestamp\":1700000000}," +
                    "{\"messageID\":\"gp1.old\",\"from\":\"Old\",\"subject\":\"Locked\",\"timestamp\":1699800000}," +
                    "{\"id\":\"gp1.ok\",\"from\":\"GitHub\",\"subject\":\"OTP 849201\",\"timestamp\":1699999900,\"time_ago\":\"1m\"}" +
                    "]}",
            ),
        )

        val gen = api.generateEmail(
            baseUrl = "https://www.emailnator.com",
            types = listOf(EmailType.PLUS_GMAIL),
            sessionCookie = "manual=1",
        )
        assertThat(gen).isInstanceOf(AppResult.Success::class.java)
        val address = (gen as AppResult.Success).data
        assertThat(address.email).isEqualTo("test+1@gmail.com")
        assertThat(address.emailType).isEqualTo(EmailType.PLUS_GMAIL)

        val listRes = api.messageList(
            baseUrl = "https://www.emailnator.com",
            email = address.email,
            includeAds = false,
            includeLocked = true,
            sessionCookie = "manual=1",
        )
        assertThat(listRes).isInstanceOf(AppResult.Success::class.java)
        val messages = (listRes as AppResult.Success).data
        assertThat(messages).hasSize(2)
        assertThat(messages[0].id).isEqualTo("gp1.old")
        assertThat(messages[0].isLocked).isTrue()
        assertThat(messages[1].id).isEqualTo("gp1.ok")
        assertThat(messages[1].isLocked).isFalse()
        assertThat(messages[1].extractedCodes).containsExactly("849201")

        val secondCookie = recordedRequests[1].header("Cookie")
        assertThat(secondCookie).contains("manual=1")
        assertThat(secondCookie).contains("XSRF-TOKEN=abc123")
    }

    @Test
    fun nonJsonChallengePage_mapsToChallengeOrNonJsonError() = runTest {
        val callFactory = FakeCallFactory { request ->
            buildResponse(
                url = request.url.toString(),
                code = 200,
                body = "<!DOCTYPE html><html><title>Just a moment...</title></html>",
            )
        }
        val api = EmailnatorApiClient(callFactory = callFactory, json = json, sleeper = {})

        val res = api.generateEmail("https://www.emailnator.com", listOf(EmailType.DOMAIN), null)
        assertThat(res).isInstanceOf(AppResult.Failure::class.java)
        assertThat((res as AppResult.Failure).error).isInstanceOf(AppError.ChallengeOrNonJson::class.java)
    }

    @Test
    fun http429_retriesWithBackoffAndSucceeds() = runTest {
        var attempts = 0
        val delays = mutableListOf<Long>()
        val callFactory = FakeCallFactory { request ->
            attempts++
            if (attempts == 1) {
                buildResponse(request.url.toString(), 429, "{\"message\":\"Too many requests\"}")
            } else {
                buildResponse(request.url.toString(), 200, "{\"status\":\"success\"}")
            }
        }
        val api = EmailnatorApiClient(
            callFactory = callFactory,
            json = json,
            maxRetries = 2,
            initialBackoffMs = 500L,
            sleeper = { delays.add(it) },
        )

        val res = api.extendEmail("https://www.emailnator.com", "abc@tmpnator.live", null)
        assertThat(res).isEqualTo(AppResult.Success(true))
        assertThat(attempts).isEqualTo(2)
        assertThat(delays).containsExactly(500L)
    }

    @Test
    fun http404_mapsToMessageNotFoundWithoutRetrying() = runTest {
        var attempts = 0
        val callFactory = FakeCallFactory { request ->
            attempts++
            buildResponse(request.url.toString(), 404, "{\"message\":\"Message missing\"}")
        }
        val api = EmailnatorApiClient(callFactory = callFactory, json = json, sleeper = {})

        val res = api.getMessage("https://www.emailnator.com", "gp1.missing")
        assertThat(attempts).isEqualTo(1)
        assertThat(res).isInstanceOf(AppResult.Failure::class.java)
        assertThat((res as AppResult.Failure).error).isInstanceOf(AppError.MessageNotFound::class.java)
    }

    private fun buildResponse(
        url: String,
        code: Int,
        body: String,
        setCookie: String? = null,
    ): Response {
        val req = Request.Builder().url(url).build()
        val builder = Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("HTTP $code")
            .body(body.toResponseBody("application/json".toMediaType()))
        if (setCookie != null) {
            builder.addHeader("Set-Cookie", setCookie)
        }
        return builder.build()
    }

    private class FakeCallFactory(
        private val handler: (Request) -> Response,
    ) : Call.Factory {
        override fun newCall(request: Request): Call = object : Call {
            private var executed = false
            private var canceled = false
            override fun request(): Request = request
            override fun execute(): Response {
                executed = true
                return handler(request)
            }
            override fun enqueue(responseCallback: Callback) {
                try {
                    responseCallback.onResponse(this, execute())
                } catch (e: IOException) {
                    responseCallback.onFailure(this, e)
                }
            }
            override fun cancel() { canceled = true }
            override fun isExecuted(): Boolean = executed
            override fun isCanceled(): Boolean = canceled
            override fun timeout(): Timeout = Timeout.NONE
            override fun clone(): Call = newCall(request)
        }
    }
}
