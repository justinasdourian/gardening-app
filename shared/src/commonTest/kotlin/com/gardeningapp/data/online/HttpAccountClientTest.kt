package com.gardeningapp.data.online

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException

class HttpAccountClientTest {
    private val caller = Caller("token", "phone")
    private var request: HttpRequestData? = null

    private fun client(status: HttpStatusCode, body: String) = HttpAccountClient(
        MockEngine {
            request = it
            respond(body, status)
        },
        "https://example.com",
    )

    private suspend fun problem(status: HttpStatusCode, body: String) =
        (client(status, body).account(caller) as AccountReply.Problem).problem

    @Test
    fun `the account is read with its ready collections`() = runTest {
        val body = """{"accountId":"a","activePhone":null,
            "collections":[{"id":"g","kind":"garden","formatVersion":1,"lastChange":4,"records":2}]}"""

        val reply = client(HttpStatusCode.OK, body).account(caller)

        val account = AccountClient.Account("a", listOf(AccountCollection("g", "garden", 4)))
        assertEquals(AccountReply.Ok(account), reply)
        assertEquals("Bearer token", request?.headers?.get("Authorization"))
        assertEquals("phone", request?.headers?.get("Phone-Id"))
    }

    @Test
    fun `a save sends each collection with its records and reads their change numbers`() = runTest {
        val client = client(HttpStatusCode.OK, """{"saved":[{"collection":"g","id":"b","change":9}]}""")
        val change = RecordChange("g", "b", "bed", base = 3, contents = null)

        val reply = client.save(caller, listOf(SavingCollection("g", 1, isComplete = true)), listOf(change))

        assertEquals(AccountReply.Ok(listOf(SavedChange("g", "b", 9))), reply)
        assertEquals(
            """{"collections":[{"id":"g","formatVersion":1,"isComplete":true,""" +
                """"records":[{"id":"b","kind":"bed","base":3,"contents":null}]}]}""",
            request?.body?.toByteArray()?.decodeToString(),
        )
    }

    @Test
    fun `each refusal is told apart`() = runTest {
        assertEquals(AccountProblem.NoAccount, problem(HttpStatusCode.NotFound, """{"error":"no_account"}"""))
        assertEquals(AccountProblem.SignInRequired, problem(HttpStatusCode.Unauthorized, "{}"))
        assertEquals(
            AccountProblem.NotActive("Pixel 9"),
            problem(HttpStatusCode.Conflict, """{"error":"not_active","activePhone":"Pixel 9"}"""),
        )
        assertEquals(
            AccountProblem.OldVersion(listOf(SavedChange("g", "b", 5))),
            problem(
                HttpStatusCode.Conflict,
                """{"error":"old_version","records":[{"collection":"g","id":"b","change":5}]}""",
            ),
        )
        assertEquals(AccountProblem.NewerFormat, problem(HttpStatusCode.Conflict, """{"error":"newer_format"}"""))
        assertEquals(AccountProblem.Failed, problem(HttpStatusCode.ServiceUnavailable, "<html>"))
    }

    @Test
    fun `an answer that isn't what was asked for is a failure`() = runTest {
        assertEquals(AccountProblem.Failed, problem(HttpStatusCode.OK, "{}"))
        assertEquals(AccountProblem.Failed, problem(HttpStatusCode.OK, "not json"))
    }

    @Test
    fun `no connection is offline`() = runTest {
        val client = HttpAccountClient(MockEngine { throw IOException("unreachable") }, "https://example.com")

        assertEquals(AccountReply.Problem(AccountProblem.Offline), client.account(caller))
    }
}
