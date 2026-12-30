package com.gardeningapp.data.online

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** [AccountClient] over HTTPS. Each phone's app brings its own [engine] and the address of the service. */
class HttpAccountClient(
    engine: HttpClientEngine,
    private val baseUrl: String,
    private val timeoutMillis: Long = TIMEOUT_MILLIS,
) : AccountClient {
    private val http = HttpClient(engine) {
        install(HttpTimeout) {
            requestTimeoutMillis = timeoutMillis
            connectTimeoutMillis = timeoutMillis
            socketTimeoutMillis = timeoutMillis
        }
    }

    override suspend fun account(caller: Caller): AccountReply<AccountClient.Account> = attempt(
        { http.get("$baseUrl/v1/account") { signed(caller) } },
    ) { json ->
        val phone = json["activePhone"] as? JsonObject
        AccountClient.Account(
            id = json.text("accountId"),
            collections = json.getValue("collections").jsonArray.map {
                val row = it.jsonObject
                AccountCollection(
                    id = row.text("id"),
                    kind = row.text("kind"),
                    lastChange = row.number("lastChange"),
                    lastSavedAt = row["lastSavedAt"]?.jsonPrimitive?.contentOrNull,
                )
            },
            activePhone = phone?.let {
                ActivePhone(it["model"]?.jsonPrimitive?.contentOrNull, it.getValue("isThisPhone").jsonPrimitive.boolean)
            },
        )
    }

    override suspend fun activate(caller: Caller, model: String): AccountReply<String> = attempt(
        { post("/v1/account/activate", caller, buildJsonObject { put("model", model) }) },
    ) { it.text("accountId") }

    override suspend fun createCollection(
        caller: Caller,
        id: String,
        kind: String,
        formatVersion: Int,
    ): AccountReply<Long> = attempt(
        {
            val body = buildJsonObject {
                put("id", id)
                put("kind", kind)
                put("formatVersion", formatVersion)
            }
            post("/v1/collections", caller, body)
        },
    ) { it["lastChange"]?.jsonPrimitive?.long ?: 0 }

    override suspend fun save(
        caller: Caller,
        collections: List<SavingCollection>,
        records: List<RecordChange>,
    ): AccountReply<List<SavedChange>> = attempt(
        { post("/v1/changes", caller, changesBody(collections, records)) },
    ) { json -> json.getValue("saved").jsonArray.map { it.jsonObject.savedChange() } }

    override suspend fun records(caller: Caller, id: String): AccountReply<DownloadedCollection> {
        val records = mutableListOf<OnlineRecord>()
        val changes = mutableMapOf<String, Long>()
        val deleted = mutableListOf<DeletedRecord>()
        var formatVersion = 0
        var after = 0L
        while (true) {
            val reply = attempt({ http.get("$baseUrl/v1/collections/$id/records?after=$after") { signed(caller) } }) {
                it
            }
            val json = when (reply) {
                is AccountReply.Problem -> return reply
                is AccountReply.Ok -> reply.value
            }
            val next = try {
                formatVersion = json.getValue("collection").jsonObject.number("formatVersion").toInt()
                json.getValue("records").jsonArray.forEach {
                    val row = it.jsonObject
                    val recordId = row.text("id")
                    val contents = row["contents"] as? JsonObject
                    // A record that changed between two pages comes again, and the later copy counts.
                    records.removeAll { record -> record.id == recordId }
                    deleted.removeAll { record -> record.id == recordId }
                    if (contents == null) {
                        changes.remove(recordId)
                        deleted += DeletedRecord(recordId, row.text("kind"), row.number("change"))
                    } else {
                        changes[recordId] = row.number("change")
                        records += OnlineRecord(id, recordId, row.text("kind"), contents)
                    }
                }
                json["next"]?.jsonPrimitive?.longOrNull
            } catch (_: IllegalArgumentException) {
                return AccountReply.Problem(AccountProblem.Failed)
            } catch (_: NoSuchElementException) {
                return AccountReply.Problem(AccountProblem.Failed)
            }
            after = next ?: return AccountReply.Ok(DownloadedCollection(id, formatVersion, records, changes, deleted))
        }
    }

    override suspend fun saveLeftOut(
        caller: Caller,
        collections: List<SavingCollection>,
        records: List<RecordChange>,
    ): AccountReply<Unit> = attempt(
        { post("/v1/changes", caller, changesBody(collections, records, isLeftOut = true)) },
    ) {}

    override suspend fun deleteAccount(caller: Caller): AccountReply<Unit> = attempt(
        { http.delete("$baseUrl/v1/account") { signed(caller) } },
    ) {}

    private fun changesBody(
        collections: List<SavingCollection>,
        records: List<RecordChange>,
        isLeftOut: Boolean = false,
    ): JsonObject {
        val byCollection = records.groupBy { it.collectionId }
        return buildJsonObject {
            if (isLeftOut) put("isLeftOut", true)
            putJsonArray("collections") {
                collections.forEach { collection ->
                    addJsonObject {
                        put("id", collection.id)
                        put("formatVersion", collection.formatVersion)
                        put("isComplete", collection.isComplete)
                        putJsonArray("records") {
                            byCollection[collection.id].orEmpty().forEach { record ->
                                addJsonObject {
                                    put("id", record.id)
                                    put("kind", record.kind)
                                    put("base", record.base)
                                    put("contents", record.contents ?: JsonNull)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun post(path: String, caller: Caller, body: JsonObject): HttpResponse =
        http.post("$baseUrl$path") {
            signed(caller)
            setBody(TextContent(body.toString(), ContentType.Application.Json))
        }

    private fun HttpRequestBuilder.signed(caller: Caller) {
        header(HttpHeaders.Authorization, "Bearer ${caller.token}")
        header("Phone-Id", caller.phoneId)
    }

    // Off the caller's dispatcher so the limit is measured in real time, under a test's clock too.
    private suspend fun <T> attempt(request: suspend () -> HttpResponse, read: (JsonObject) -> T): AccountReply<T> =
        withContext(Dispatchers.Default) {
            try {
                val response = request()
                val text = response.bodyAsText()
                if (response.status.value !in SUCCESS) {
                    AccountReply.Problem(problem(response.status.value, text))
                } else {
                    AccountReply.Ok(read(if (text.isEmpty()) JsonObject(emptyMap()) else parse(text)))
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: HttpRequestTimeoutException) {
                AccountReply.Problem(AccountProblem.Failed)
            } catch (_: SocketTimeoutException) {
                AccountReply.Problem(AccountProblem.Failed)
            } catch (_: ConnectTimeoutException) {
                AccountReply.Problem(AccountProblem.Failed)
            } catch (_: IOException) {
                AccountReply.Problem(AccountProblem.Offline)
            } catch (_: IllegalArgumentException) {
                // A body that isn't the JSON the service sends.
                AccountReply.Problem(AccountProblem.Failed)
            } catch (_: NoSuchElementException) {
                AccountReply.Problem(AccountProblem.Failed)
            }
        }

    private fun problem(status: Int, text: String): AccountProblem {
        val json = runCatching { parse(text) }.getOrNull()
        val code = json?.get("error")?.jsonPrimitive?.contentOrNull
        return when {
            status == UNAUTHORIZED -> AccountProblem.SignInRequired

            code == "no_account" -> AccountProblem.NoAccount

            code == "not_active" -> AccountProblem.NotActive(json["activePhone"]?.jsonPrimitive?.contentOrNull)

            code == "old_version" -> AccountProblem.OldVersion(
                json["records"]?.jsonArray.orEmpty().map { it.jsonObject.savedChange() },
            )

            code == "newer_format" -> AccountProblem.NewerFormat

            code == "sign_in_again" -> AccountProblem.SignInAgain

            else -> AccountProblem.Failed
        }
    }

    private fun parse(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    private fun JsonObject.number(key: String): Long = getValue(key).jsonPrimitive.long

    private fun JsonObject.savedChange() = SavedChange(text("collection"), text("id"), number("change"))

    private companion object {
        /** A save of 500 records on a slow connection takes a while. */
        const val TIMEOUT_MILLIS = 30_000L
        const val UNAUTHORIZED = 401
        val SUCCESS = 200..299
    }
}
