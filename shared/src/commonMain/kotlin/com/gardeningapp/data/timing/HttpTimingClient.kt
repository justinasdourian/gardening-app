package com.gardeningapp.data.timing

import com.gardeningapp.data.Sowing
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * [TimingClient] over HTTPS. Each phone's app brings its own [engine] and the address of the service; see
 * server/README.md for the request. It never retries.
 */
class HttpTimingClient(
    engine: HttpClientEngine,
    private val baseUrl: String,
    private val timeoutMillis: Long = TIMEOUT_MILLIS,
    /** Her sign-in token, so a suggestion counts toward her account. Null when she isn't signed in. */
    private val token: suspend () -> String? = { null },
) : TimingClient {
    // The request limit doesn't cover reading the answer, so a stalled one needs the socket's too.
    private val http = HttpClient(engine) {
        install(HttpTimeout) {
            requestTimeoutMillis = timeoutMillis
            connectTimeoutMillis = timeoutMillis
            socketTimeoutMillis = timeoutMillis
        }
    }

    // Off the caller's dispatcher so the limit is measured in real time, under a test's clock too.
    override suspend fun ask(question: TimingQuestion, phoneId: String): TimingReply =
        withContext(Dispatchers.Default) {
            withTimeoutOrNull(timeoutMillis) { send(question, phoneId) }
        } ?: TimingReply.Failed(SuggestionError.Unavailable)

    private suspend fun send(question: TimingQuestion, phoneId: String): TimingReply = try {
        val signedIn = token()
        read(
            http.post("$baseUrl/v1/timing") {
                signedIn?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(TextContent(body(question, phoneId), ContentType.Application.Json))
            },
        )
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: HttpRequestTimeoutException) {
        // She is online; the service is just slow.
        TimingReply.Failed(SuggestionError.Unavailable)
    } catch (_: SocketTimeoutException) {
        TimingReply.Failed(SuggestionError.Unavailable)
    } catch (_: ConnectTimeoutException) {
        TimingReply.Failed(SuggestionError.Unavailable)
    } catch (_: IOException) {
        TimingReply.Failed(SuggestionError.Offline)
    } catch (_: IllegalArgumentException) {
        // A body that isn't the JSON the service sends.
        TimingReply.Failed(SuggestionError.Unavailable)
    }

    private suspend fun read(response: HttpResponse): TimingReply = when (response.status) {
        HttpStatusCode.OK -> suggestion(Json.parseToJsonElement(response.bodyAsText()).jsonObject)
        HttpStatusCode.UnprocessableEntity -> TimingReply.Failed(SuggestionError.NotACrop)
        HttpStatusCode.TooManyRequests -> TimingReply.Failed(SuggestionError.DailyLimit)
        else -> TimingReply.Failed(SuggestionError.Unavailable)
    }

    private fun suggestion(json: JsonObject): TimingReply {
        fun days(key: String): Int? = json[key]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 }
        val harvest = days("daysToHarvest") ?: return TimingReply.Failed(SuggestionError.Unavailable)
        return TimingReply.Found(
            TimingSuggestion(harvest, days("thinAtDays"), days("fertilizeStartDays"), days("fertilizeEveryDays")),
        )
    }

    private fun body(question: TimingQuestion, phoneId: String): String = buildJsonObject {
        put("crop", question.crop)
        put("variety", question.variety.orEmpty())
        put("sowing", if (question.sowing == Sowing.Sown) "sown" else "planted")
        put("zone", question.zone)
        put("phoneId", phoneId)
    }.toString()

    private companion object {
        /** Longer than the service takes to give up on Claude. */
        const val TIMEOUT_MILLIS = 12_000L
    }
}
