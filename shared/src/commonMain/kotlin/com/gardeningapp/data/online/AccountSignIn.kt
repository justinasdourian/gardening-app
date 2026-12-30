package com.gardeningapp.data.online

import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenList
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** A garden as the sheet after signing in lists it. [wasRenamed] when it took a new name to tell it apart. */
data class AddedGarden(val gardenId: Long, val isFromAccount: Boolean, val wasRenamed: Boolean)

/** What came of her signing in. */
sealed interface SignInOutcome {
    data object Canceled : SignInOutcome

    data object Failed : SignInOutcome

    data object Created : SignInOutcome

    /**
     * [restored] is how many gardens came onto a phone that had nothing. [added] lists every garden when the account's
     * joined ones already on the phone.
     */
    data class SignedIn(val restored: Int = 0, val added: List<AddedGarden> = emptyList()) : SignInOutcome

    /** The phone's gardens are saved in another account. [AccountSignIn.addCopies] or [AccountSignIn.cancel]. */
    data object NeedsCopies : SignInOutcome

    data object LoadFailed : SignInOutcome

    data object NeedsUpdate : SignInOutcome
}

/**
 * Signs her in, brings the phone up to the account and makes it the one that saves. Nothing on the phone changes,
 * and no account is made, until everything in the account has been loaded and checked.
 */
class AccountSignIn internal constructor(
    private val db: GardenDatabase,
    private val gardens: GardenList,
    private val auth: SignIn,
    private val client: AccountClient,
    private val account: AccountStore,
    private val saver: GardenSaver,
    private val catchUp: CatchUp,
    private val session: AccountSession,
    private val phoneModel: suspend () -> String,
) {
    private var email = ""

    /** Whether there is no account for the Google account she picked, so its sign-in record can go if she stops. */
    private var isNewToUs = false

    /** True from when this phone starts taking over, after which stopping would leave things half done. */
    private var isTakingOver = false

    /** [onTakingOver] is called when it is too late to cancel. */
    suspend fun signIn(onLoading: () -> Unit = {}, onTakingOver: () -> Unit = {}): SignInOutcome {
        if (!finishRequestedDeletion()) return SignInOutcome.Failed
        if (account.current().isUserDeletionPending) {
            val stopped = removeDeletedUser()
            if (stopped != null) return stopped
        }
        email = when (val result = auth.signIn()) {
            is SignIn.Result.Done -> result.email
            SignIn.Result.Canceled -> return SignInOutcome.Canceled
            SignIn.Result.Failed, SignIn.Result.WrongAccount -> return SignInOutcome.Failed
        }
        return proceed(isAddingCopies = false, onLoading, onTakingOver)
    }

    /** Goes on with a sign-in that asked about copies. */
    suspend fun addCopies(onLoading: () -> Unit = {}, onTakingOver: () -> Unit = {}): SignInOutcome =
        proceed(isAddingCopies = true, onLoading, onTakingOver)

    /**
     * Gives up a sign-in partway, leaving the phone and any other phone as they were. Does nothing once this phone has
     * started taking over.
     */
    suspend fun cancel() {
        if (!isTakingOver) undoSignIn()
    }

    private suspend fun undoSignIn() {
        if (isNewToUs) auth.deleteUser()
        auth.signOut()
    }

    /** Removes the sign-in record left over from deleting an account. */
    suspend fun finishDeletion(): Boolean {
        if (!auth.deleteUser()) return false
        auth.signOut()
        account.setUserDeletionPending(false)
        return true
    }

    /**
     * For a deletion whose answer never arrived: finds out whether the account went. False when that can't be told.
     */
    private suspend fun finishRequestedDeletion(): Boolean {
        if (!account.current().isDeletionRequested || !auth.isSignedIn) return true
        return when (val reply = lookUp()) {
            is AccountReply.Ok -> {
                account.setDeletionRequested(false)
                true
            }

            is AccountReply.Problem -> when (reply.problem) {
                AccountProblem.NoAccount -> {
                    forgetDeletedAccount(db, account)
                    true
                }

                // Her old sign-in no longer works, so a new one finds out what became of the account.
                AccountProblem.SignInRequired -> {
                    auth.signOut()
                    true
                }

                else -> false
            }
        }
    }

    /**
     * Removes the sign-in record of a deleted account, asking her to confirm with Google when her sign-in is too old
     * to do it. Returns how signing in stops, or null to carry on.
     */
    private suspend fun removeDeletedUser(): SignInOutcome? {
        if (finishDeletion()) return null
        if (!auth.isSignedIn) return SignInOutcome.Failed
        return when (auth.confirm()) {
            is SignIn.Result.Done -> if (finishDeletion()) null else SignInOutcome.Failed
            SignIn.Result.Canceled -> SignInOutcome.Canceled
            SignIn.Result.Failed, SignIn.Result.WrongAccount -> SignInOutcome.Failed
        }
    }

    private suspend fun proceed(
        isAddingCopies: Boolean,
        onLoading: () -> Unit,
        onTakingOver: () -> Unit,
    ): SignInOutcome {
        isNewToUs = false
        isTakingOver = false
        val found = when (val reply = lookUp()) {
            is AccountReply.Ok -> reply.value

            is AccountReply.Problem ->
                if (reply.problem == AccountProblem.NoAccount) null else return abandon(SignInOutcome.Failed)
        }
        val isNew = found == null
        isNewToUs = isNew
        // The account this phone knew was deleted, and there is no other to ask her about.
        val known = account.current()
        if (isNew && known.accountId != null && known.email == email) forgetAccount(db, account)
        val isFromOtherAccount = db.onlineDao().collections().any { it.accountId != found?.id }
        if (isFromOtherAccount && !isAddingCopies) return SignInOutcome.NeedsCopies

        var copy: AccountCopy? = null
        if (found != null && found.collections.isNotEmpty()) {
            onLoading()
            copy = when (val loaded = load(found)) {
                is Loaded.Copy -> loaded.copy
                is Loaded.Not -> return abandon(loaded.outcome)
            }
        }

        onTakingOver()
        isTakingOver = true
        return try {
            withContext(NonCancellable) { takeOver(found, copy, isNew, isFromOtherAccount) }
        } finally {
            isTakingOver = false
        }
    }

    private suspend fun takeOver(
        found: AccountClient.Account?,
        loaded: AccountCopy?,
        isNew: Boolean,
        isFromOtherAccount: Boolean,
    ): SignInOutcome {
        var copy = loaded
        val id = when (val reply = session.call { client.activate(it, phoneModel()) }) {
            is AccountReply.Ok -> reply.value
            is AccountReply.Problem -> return abandon(SignInOutcome.Failed)
        }
        isNewToUs = false
        // Another phone may have saved while this one was loading.
        val now = (lookUp() as? AccountReply.Ok)?.value ?: return abandon(SignInOutcome.Failed)
        if (changes(now) != found?.let(::changes).orEmpty()) {
            copy = when (val again = load(now)) {
                is Loaded.Copy -> again.copy
                is Loaded.Not -> return abandon(again.outcome)
            }
        }
        return finish(id, copy, isNew, isFromOtherAccount)
    }

    private fun changes(account: AccountClient.Account) = account.collections.map { it.id to it.lastChange }

    private suspend fun finish(
        id: String,
        copy: AccountCopy?,
        isNew: Boolean,
        isFromOtherAccount: Boolean,
    ): SignInOutcome {
        val before = activeGardens()
        val names = db.recordDao().gardens().associate { it.uid to it.name }
        val hadNothing = before.isEmpty() && db.recordDao().packets().isEmpty()
        val outcome = saver.alone {
            when {
                copy != null -> when (val reply = catchUp.apply(copy, isFromOtherAccount)) {
                    is AccountReply.Problem -> null
                    is AccountReply.Ok -> reply.value
                }

                else -> {
                    if (isFromOtherAccount) catchUp.makeCopies()
                    CaughtUp(emptyList(), latestGardenId = null)
                }
            }.also {
                if (it != null) account.signedIn(id, email)
            }
        } ?: return abandon(SignInOutcome.LoadFailed)
        saver.start()
        if (copy != null) saver.notePhoneReplaced()
        if (isNew) return SignInOutcome.Created
        return if (copy == null) SignInOutcome.SignedIn() else summary(before, names, hadNothing, outcome, copy)
    }

    /** Which of the gardens now on the phone came from where. */
    private suspend fun summary(
        before: Set<String>,
        names: Map<String, String>,
        hadNothing: Boolean,
        caughtUp: CaughtUp,
        copy: AccountCopy,
    ): SignInOutcome {
        val after = activeGardens()
        val theirs = copy.collections.map { it.id }.toSet()
        if (hadNothing) {
            open(caughtUp.latestGardenId)
            return SignInOutcome.SignedIn(restored = after.size)
        }
        val joined = after.any { it !in before && it in theirs }
        val mine = after.any { it in before && it !in theirs }
        if (!joined || !mine) return SignInOutcome.SignedIn()
        open(caughtUp.latestGardenId)
        val rows = db.recordDao().gardens().associateBy { it.uid }
        return SignInOutcome.SignedIn(
            added = after.map {
                val row = rows.getValue(it)
                AddedGarden(row.id, it in theirs, wasRenamed = it !in theirs && names[it] != row.name)
            },
        )
    }

    private suspend fun activeGardens(): Set<String> =
        db.recordDao().gardens().filter { it.removedDate == null }.map { it.uid }.toSet()

    private suspend fun open(uid: String?) {
        val garden = db.recordDao().gardens().firstOrNull { it.uid == uid && it.removedDate == null } ?: return
        gardens.show(garden.id)
    }

    private sealed interface Loaded {
        data class Copy(val copy: AccountCopy) : Loaded

        data class Not(val outcome: SignInOutcome) : Loaded
    }

    private suspend fun load(found: AccountClient.Account): Loaded = when (val reply = catchUp.download(found)) {
        is AccountReply.Problem -> Loaded.Not(SignInOutcome.LoadFailed)

        is AccountReply.Ok ->
            if (reply.value.collections.any { it.formatVersion > RecordFormat.VERSION }) {
                Loaded.Not(SignInOutcome.NeedsUpdate)
            } else {
                Loaded.Copy(reply.value)
            }
    }

    private suspend fun lookUp(): AccountReply<AccountClient.Account> = session.call { client.account(it) }

    private suspend fun abandon(outcome: SignInOutcome): SignInOutcome {
        undoSignIn()
        return outcome
    }
}
