package com.gardeningapp.data.online

import com.gardeningapp.data.GardenDatabase

/** What came of her signing in. */
enum class SignInOutcome {
    Canceled,
    Failed,
    Created,
    SignedIn,
}

/**
 * Signs her in and makes this phone the one that saves. Nothing on the phone changes, and no account is made, until
 * the account has been looked up and found safe to save to.
 */
class AccountSignIn(
    private val db: GardenDatabase,
    private val auth: SignIn,
    private val client: AccountClient,
    private val account: AccountStore,
    private val saver: GardenSaver,
    private val phoneId: suspend () -> String,
    private val phoneModel: suspend () -> String,
) {
    suspend fun signIn(): SignInOutcome {
        val email = when (val result = auth.signIn()) {
            is SignIn.Result.Done -> result.email
            SignIn.Result.Canceled -> return SignInOutcome.Canceled
            SignIn.Result.Failed -> return SignInOutcome.Failed
        }
        val token = auth.token() as? SignIn.Token.Current ?: return abandon(isNewToUs = false)
        val caller = Caller(token.value, phoneId())
        val found = when (val reply = client.account(caller)) {
            is AccountReply.Ok -> reply.value

            is AccountReply.Problem ->
                if (reply.problem == AccountProblem.NoAccount) null else return abandon(isNewToUs = false)
        }
        if (!canSaveTo(found)) return abandon(isNewToUs = found == null)

        val id = when (val reply = client.activate(caller, phoneModel())) {
            is AccountReply.Ok -> reply.value
            is AccountReply.Problem -> return abandon(isNewToUs = found == null)
        }
        account.signedIn(id, email)
        saver.start()
        return if (found == null) SignInOutcome.Created else SignInOutcome.SignedIn
    }

    // TODO(accounts PR 6): restore and merge, and ask before saving to a different account. Until then, signing in
    // stops wherever saving could overwrite what is online or put her gardens in another account.
    private suspend fun canSaveTo(found: AccountClient.Account?): Boolean {
        val rows = db.onlineDao().collections()
        if (found == null) return rows.isEmpty()
        if (rows.any { it.accountId != found.id }) return false
        val saved = rows.associate { it.id to it.changeNumber }
        return found.collections.all { saved[it.id] == it.lastChange }
    }

    private suspend fun abandon(isNewToUs: Boolean): SignInOutcome {
        if (isNewToUs) auth.deleteUser()
        auth.signOut()
        return SignInOutcome.Failed
    }
}
