package com.gardeningapp.data.online

import com.gardeningapp.data.GardenDatabase
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** What came of asking to delete her account. */
enum class DeleteOutcome {
    Deleted,
    Canceled,
    Failed,

    /** She picked a different Google account, so nothing was deleted. */
    WrongAccount,
}

private val LAST_SAVE_LIMIT = 5.seconds

/** Signing out and deleting the account. Both leave the gardens on the phone. */
class AccountLeaving internal constructor(
    private val db: GardenDatabase,
    private val auth: SignIn,
    private val client: AccountClient,
    private val account: AccountStore,
    private val saver: GardenSaver,
    private val session: AccountSession,
    private val signIn: AccountSignIn,
    /** The app's own, so that closing the screen can't stop a deletion partway. */
    private val scope: CoroutineScope,
) {
    /** Tries once more to save what is left, for a few seconds, and signs out either way. */
    suspend fun signOut() {
        // Timed by the real clock, since the save works off the caller's dispatcher.
        withContext(Dispatchers.Default) { withTimeoutOrNull(LAST_SAVE_LIMIT) { saver.save() } }
        saver.stop()
        saver.alone {
            account.signedOut()
            auth.signOut()
        }
    }

    /** Has her confirm with Google, then erases everything online. [onDeleting] is called once that starts. */
    suspend fun delete(onDeleting: () -> Unit = {}): DeleteOutcome {
        when (auth.confirm()) {
            is SignIn.Result.Done -> Unit
            SignIn.Result.Canceled -> return DeleteOutcome.Canceled
            SignIn.Result.WrongAccount -> return DeleteOutcome.WrongAccount
            SignIn.Result.Failed -> return DeleteOutcome.Failed
        }
        onDeleting()
        return scope.async { erase() }.await()
    }

    private suspend fun erase(): DeleteOutcome {
        // Saving stops first, so nothing is made again in an account that is going.
        saver.stop()
        val isDeleted = saver.alone {
            // Written down first, in case the answer never arrives.
            account.setDeletionRequested(true)
            val reply = session.call { client.deleteAccount(it) }
            val isGone = reply is AccountReply.Ok ||
                (reply as AccountReply.Problem).problem == AccountProblem.NoAccount
            if (isGone) forgetDeletedAccount(db, account)
            isGone
        }
        if (!isDeleted) {
            saver.start()
            return DeleteOutcome.Failed
        }
        // If Google's record can't go now, it is tried again before anyone can sign in.
        signIn.finishDeletion()
        return DeleteOutcome.Deleted
    }
}
