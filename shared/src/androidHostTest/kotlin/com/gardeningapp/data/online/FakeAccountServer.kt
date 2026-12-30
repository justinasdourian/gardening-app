package com.gardeningapp.data.online

import kotlinx.serialization.json.JsonObject

/** The server's rules for saving, as server/README.md has them, with a way to make a request go wrong. */
internal class FakeAccountServer : AccountClient {
    data class Stored(val contents: JsonObject?, val change: Long)

    class Kept(val kind: String) {
        var lastChange = 0L
        var isReady = false
        val records = mutableMapOf<String, Stored>()
    }

    val collections = mutableMapOf<String, Kept>()
    var accountId: String? = null
    var activations = 0
    val saves = mutableListOf<List<RecordChange>>()

    /** Answers the next request with this instead. */
    var nextProblem: AccountProblem? = null

    /** The next save is kept but its answer never arrives. */
    var isNextReplyLost = false

    /** Saves after this many fail, as if the app had been closed. */
    var savesAllowed = Int.MAX_VALUE

    fun live(): Map<String, JsonObject> = collections.values.flatMap { it.records.entries }
        .mapNotNull { (id, stored) -> stored.contents?.let { id to it } }
        .toMap()

    override suspend fun account(caller: Caller): AccountReply<AccountClient.Account> = answer {
        val id = accountId ?: return AccountReply.Problem(AccountProblem.NoAccount)
        val ready = collections.filterValues { it.isReady }
            .map { (collectionId, kept) -> AccountCollection(collectionId, kept.kind, kept.lastChange) }
        AccountReply.Ok(AccountClient.Account(id, ready))
    }

    override suspend fun activate(caller: Caller, model: String): AccountReply<String> = answer {
        activations++
        if (accountId == null) accountId = "account"
        AccountReply.Ok(requireNotNull(accountId))
    }

    override suspend fun createCollection(
        caller: Caller,
        id: String,
        kind: String,
        formatVersion: Int,
    ): AccountReply<Unit> = answer {
        collections.getOrPut(id) { Kept(kind) }
        AccountReply.Ok(Unit)
    }

    override suspend fun save(
        caller: Caller,
        collections: List<SavingCollection>,
        records: List<RecordChange>,
    ): AccountReply<List<SavedChange>> = answer {
        if (savesAllowed-- <= 0) return AccountReply.Problem(AccountProblem.Offline)
        val outdated = records.mapNotNull { record ->
            val stored = this.collections.getValue(record.collectionId).records[record.id] ?: return@mapNotNull null
            SavedChange(record.collectionId, record.id, stored.change)
                .takeIf { stored.change > record.base && stored.contents != record.contents }
        }
        if (outdated.isNotEmpty()) return AccountReply.Problem(AccountProblem.OldVersion(outdated))
        saves += records
        val saved = records.map { record ->
            val kept = this.collections.getValue(record.collectionId)
            val stored = kept.records[record.id]
            val change = if (stored != null && stored.contents == record.contents) stored.change else ++kept.lastChange
            kept.records[record.id] = Stored(record.contents, change)
            SavedChange(record.collectionId, record.id, change)
        }
        collections.filter { it.isComplete }.forEach { this.collections.getValue(it.id).isReady = true }
        if (isNextReplyLost) {
            isNextReplyLost = false
            return AccountReply.Problem(AccountProblem.Offline)
        }
        AccountReply.Ok(saved)
    }

    private inline fun <T> answer(reply: () -> AccountReply<T>): AccountReply<T> {
        val problem = nextProblem ?: return reply()
        nextProblem = null
        return AccountReply.Problem(problem)
    }
}

/** Google's sign-in, answering as the test sets it up. */
internal class FakeSignIn : SignIn {
    override var availability = SignIn.Availability.Available
    override var isSignedIn = false
    var result: SignIn.Result = SignIn.Result.Done("robin@example.com")
    var expired = false
    var deletedUsers = 0

    override suspend fun signIn(): SignIn.Result = result.also { isSignedIn = it is SignIn.Result.Done }

    override suspend fun token(): SignIn.Token = if (expired) SignIn.Token.Expired else SignIn.Token.Current("token")

    override suspend fun signOut() {
        isSignedIn = false
    }

    override suspend fun deleteUser() {
        deletedUsers++
    }
}
