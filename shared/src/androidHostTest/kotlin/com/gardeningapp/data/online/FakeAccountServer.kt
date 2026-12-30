package com.gardeningapp.data.online

import kotlinx.serialization.json.JsonObject

/** The server's rules for saving, as server/README.md has them, with a way to make a request go wrong. */
internal class FakeAccountServer : AccountClient {
    data class Stored(val kind: String, val contents: JsonObject?, val change: Long)

    class Kept(val kind: String) {
        var lastChange = 0L
        var isReady = false
        var lastSavedAt = ""
        var formatVersion = 1
        val records = mutableMapOf<String, Stored>()
    }

    val collections = mutableMapOf<String, Kept>()
    var accountId: String? = null
    var activations = 0
    val saves = mutableListOf<List<RecordChange>>()
    val leftOut = mutableListOf<RecordChange>()
    private var activePhone: Pair<String, String>? = null
    private var clock = 0

    /** Answers the next request with this instead. */
    var nextProblem: AccountProblem? = null

    /** The next save is kept but its answer never arrives. */
    var isNextReplyLost = false

    /** Saves after this many fail, as if the app had been closed. */
    var savesAllowed = Int.MAX_VALUE

    var isDownloadFailing = false
    var isCreateFailing = false
    var isLeftOutFailing = false

    /** The next left-out records are kept but the answer never arrives. */
    var isNextLeftOutReplyLost = false

    /** The account is erased but the answer never arrives. */
    var isDeleteReplyLost = false

    /** Runs as a phone is made the one that saves. */
    var onActivate: suspend () -> Unit = {}

    fun live(): Map<String, JsonObject> = collections.values.flatMap { it.records.entries }
        .mapNotNull { (id, stored) -> stored.contents?.let { id to it } }
        .toMap()

    override suspend fun account(caller: Caller): AccountReply<AccountClient.Account> = answer {
        val id = accountId ?: return AccountReply.Problem(AccountProblem.NoAccount)
        val ready = collections.filterValues { it.isReady }.map { (collectionId, kept) ->
            AccountCollection(collectionId, kept.kind, kept.lastChange, kept.lastSavedAt.ifEmpty { null })
        }
        val phone = activePhone?.let { ActivePhone(it.second, isThisPhone = it.first == caller.phoneId) }
        AccountReply.Ok(AccountClient.Account(id, ready, phone))
    }

    override suspend fun activate(caller: Caller, model: String): AccountReply<String> = answer {
        activations++
        onActivate()
        if (accountId == null) accountId = "account"
        activePhone = caller.phoneId to model
        AccountReply.Ok(requireNotNull(accountId))
    }

    override suspend fun createCollection(
        caller: Caller,
        id: String,
        kind: String,
        formatVersion: Int,
    ): AccountReply<Long> = answer {
        if (isCreateFailing) return AccountReply.Problem(AccountProblem.Offline)
        // She has one seed list and one set of settings.
        val hasAnother = kind != GARDEN && collections.values.any { it.kind == kind && it.isReady }
        if (id !in collections && hasAnother) return AccountReply.Problem(AccountProblem.Failed)
        AccountReply.Ok(collections.getOrPut(id) { Kept(kind) }.lastChange)
    }

    override suspend fun save(
        caller: Caller,
        collections: List<SavingCollection>,
        records: List<RecordChange>,
    ): AccountReply<List<SavedChange>> = answer {
        val active = activePhone
        if (active != null && active.first != caller.phoneId) {
            return AccountReply.Problem(AccountProblem.NotActive(active.second))
        }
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
            kept.records[record.id] = Stored(record.kind, record.contents, change)
            SavedChange(record.collectionId, record.id, change)
        }
        val at = "2026-05-01T00:00:%02dZ".format(++clock)
        collections.forEach { saving ->
            val kept = this.collections.getValue(saving.id)
            kept.lastSavedAt = at
            if (saving.isComplete) kept.isReady = true
        }
        if (isNextReplyLost) {
            isNextReplyLost = false
            return AccountReply.Problem(AccountProblem.Offline)
        }
        AccountReply.Ok(saved)
    }

    override suspend fun records(caller: Caller, id: String): AccountReply<DownloadedCollection> = answer {
        if (isDownloadFailing) return AccountReply.Problem(AccountProblem.Offline)
        val kept = collections.getValue(id)
        val live = kept.records.mapNotNull { (recordId, stored) ->
            stored.contents?.let { OnlineRecord(id, recordId, stored.kind, it) }
        }
        val deleted = kept.records.filterValues { it.contents == null }
            .map { (recordId, stored) -> DeletedRecord(recordId, stored.kind, stored.change) }
        val changes = kept.records.filterValues { it.contents != null }.mapValues { it.value.change }
        AccountReply.Ok(DownloadedCollection(id, kept.formatVersion, live, changes, deleted))
    }

    override suspend fun saveLeftOut(
        caller: Caller,
        collections: List<SavingCollection>,
        records: List<RecordChange>,
    ): AccountReply<Unit> = answer {
        if (isLeftOutFailing) return AccountReply.Problem(AccountProblem.Offline)
        leftOut += records
        if (isNextLeftOutReplyLost) {
            isNextLeftOutReplyLost = false
            return AccountReply.Problem(AccountProblem.Offline)
        }
        AccountReply.Ok(Unit)
    }

    override suspend fun deleteAccount(caller: Caller): AccountReply<Unit> = answer {
        accountId = null
        activePhone = null
        collections.clear()
        if (isDeleteReplyLost) return AccountReply.Problem(AccountProblem.Offline)
        AccountReply.Ok(Unit)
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
    var confirmation: SignIn.Result = SignIn.Result.Done("robin@example.com")
    var expired = false
    var deletedUsers = 0
    var canDeleteUser = true

    /** Firebase removes a sign-in record only soon after she signed in. */
    var needsRecentSignIn = false

    override suspend fun signIn(): SignIn.Result = result.also {
        isSignedIn = it is SignIn.Result.Done
        if (isSignedIn) expired = false
    }

    override suspend fun confirm(): SignIn.Result =
        confirmation.also { if (it is SignIn.Result.Done) needsRecentSignIn = false }

    override suspend fun token(isFresh: Boolean): SignIn.Token =
        if (expired) SignIn.Token.Expired else SignIn.Token.Current("token")

    override suspend fun signOut() {
        isSignedIn = false
    }

    override suspend fun deleteUser(): Boolean {
        val isDeleted = canDeleteUser && !needsRecentSignIn
        if (isDeleted) deletedUsers++
        return isDeleted
    }
}
