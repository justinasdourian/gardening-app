package com.gardeningapp.data.online

/** The signed-in request to the server. [phoneId] tells it which phone this is. */
data class Caller(val token: String, val phoneId: String)

/** A garden, seed list or settings the account holds, ready to restore. */
data class AccountCollection(val id: String, val kind: String, val lastChange: Long)

/** The change number a saved record now has on the server. */
data class SavedChange(val collectionId: String, val recordId: String, val change: Long)

/** A collection a save names. [isComplete] once everything in it has been sent. */
data class SavingCollection(val id: String, val formatVersion: Int, val isComplete: Boolean)

/** How a request to the server went wrong. None of these throws. */
sealed interface AccountProblem {
    data object Offline : AccountProblem

    /** The server or its answer failed. Trying again later may work. */
    data object Failed : AccountProblem

    data object SignInRequired : AccountProblem

    data object NoAccount : AccountProblem

    /** Another phone, [model] when the server knows it, is the one that saves. */
    data class NotActive(val model: String?) : AccountProblem

    /** These records changed online since the phone last saw them. */
    data class OldVersion(val records: List<SavedChange>) : AccountProblem

    /** A newer Heirloom saved a collection. */
    data object NewerFormat : AccountProblem
}

sealed interface AccountReply<out T> {
    data class Ok<T>(val value: T) : AccountReply<T>

    data class Problem(val problem: AccountProblem) : AccountReply<Nothing>
}

/** The account service; see server/README.md. It never throws for a failed request. */
interface AccountClient {
    /** Her account's ID and the collections ready to restore. [AccountProblem.NoAccount] when she has none. */
    suspend fun account(caller: Caller): AccountReply<Account>

    /** Creates the account if needed and makes this phone the one that saves. Returns the account ID. */
    suspend fun activate(caller: Caller, model: String): AccountReply<String>

    suspend fun createCollection(caller: Caller, id: String, kind: String, formatVersion: Int): AccountReply<Unit>

    suspend fun save(
        caller: Caller,
        collections: List<SavingCollection>,
        records: List<RecordChange>,
    ): AccountReply<List<SavedChange>>

    data class Account(val id: String, val collections: List<AccountCollection>)
}
