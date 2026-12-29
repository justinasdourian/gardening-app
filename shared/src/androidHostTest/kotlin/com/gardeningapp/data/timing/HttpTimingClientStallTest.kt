package com.gardeningapp.data.timing

import com.gardeningapp.data.Sowing
import io.ktor.client.engine.android.Android
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.measureTimedValue
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** The Android engine against a real socket, which a mock engine can't stand in for. */
class HttpTimingClientStallTest {
    private val question = TimingQuestion("Tomato", "Sungold", Sowing.Planted, 7)

    @Test
    fun `an answer that stalls partway is unavailable, not offline after a long wait`() {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            var connection: Socket? = null
            val serving = thread {
                connection = server.accept().also {
                    it.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 100\r\n\r\n{".encodeToByteArray())
                    it.getOutputStream().flush()
                }
            }
            val client =
                HttpTimingClient(Android.create(), "http://127.0.0.1:${server.localPort}", timeoutMillis = 1_000)

            val (reply, took) = measureTimedValue { runBlocking { client.ask(question, "id-1") } }

            serving.join()
            connection?.close()
            assertEquals(TimingReply.Failed(SuggestionError.Unavailable), reply)
            assertTrue(took.inWholeSeconds < 10, "Took $took")
        }
    }
}
