package com.gardeningapp.data.timing

import com.gardeningapp.data.Sowing
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException

class HttpTimingClientTest {
    private val question = TimingQuestion("Tomato", "Sungold", Sowing.Planted, 7)

    private suspend fun ask(
        timeoutMillis: Long = 12_000,
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ) = HttpTimingClient(MockEngine(handler), "https://example.test", timeoutMillis).ask(question, "id-1")

    private suspend fun askFor(status: HttpStatusCode, body: String) = ask { respond(body, status) }

    private fun failed(error: SuggestionError) = TimingReply.Failed(error)

    @Test
    fun `the request has exactly the service's fields`() = runTest {
        var url = ""
        var body = ""

        ask {
            url = it.url.toString()
            body = it.body.toByteArray().decodeToString()
            respond("{}")
        }

        assertEquals("https://example.test/v1/timing", url)
        assertEquals("""{"crop":"Tomato","variety":"Sungold","sowing":"planted","zone":7,"phoneId":"id-1"}""", body)
    }

    @Test
    fun `an answer is read with its missing parts`() = runTest {
        val reply = askFor(
            HttpStatusCode.OK,
            """{"daysToHarvest":65,"thinAtDays":null,"fertilizeStartDays":30,"fertilizeEveryDays":null}""",
        )

        assertEquals(TimingReply.Found(TimingSuggestion(65, null, 30, null)), reply)
    }

    @Test
    fun `each refusal has its own reason`() = runTest {
        assertEquals(failed(SuggestionError.NotACrop), askFor(HttpStatusCode.UnprocessableEntity, "{}"))
        assertEquals(failed(SuggestionError.DailyLimit), askFor(HttpStatusCode.TooManyRequests, "{}"))
        assertEquals(failed(SuggestionError.Unavailable), askFor(HttpStatusCode.ServiceUnavailable, "{}"))
        assertEquals(failed(SuggestionError.Unavailable), askFor(HttpStatusCode.BadRequest, "{}"))
    }

    @Test
    fun `an unreadable answer is unavailable`() = runTest {
        assertEquals(failed(SuggestionError.Unavailable), askFor(HttpStatusCode.OK, "<html>"))
        assertEquals(failed(SuggestionError.Unavailable), askFor(HttpStatusCode.OK, """{"thinAtDays":3}"""))
    }

    @Test
    fun `no connection is offline`() = runTest {
        assertEquals(failed(SuggestionError.Offline), ask { throw IOException("no route") })
    }

    @Test
    fun `a service that takes too long is unavailable`() = runTest {
        val reply = ask(timeoutMillis = 100) {
            delay(60_000)
            respond("{}")
        }

        assertEquals(failed(SuggestionError.Unavailable), reply)
    }
}
