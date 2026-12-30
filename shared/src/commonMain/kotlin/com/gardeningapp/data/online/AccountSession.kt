package com.gardeningapp.data.online

/** Makes signed-in requests. */
internal class AccountSession(private val auth: SignIn, private val phoneId: suspend () -> String) {
    /** Runs [request] as her. A token the server turns down is refreshed and tried once more. */
    suspend fun <T> call(request: suspend (Caller) -> AccountReply<T>): AccountReply<T> {
        val first = attempt(isFresh = false, request)
        val isRefused = first is AccountReply.Problem && first.problem == AccountProblem.SignInRequired
        return if (isRefused) attempt(isFresh = true, request) else first
    }

    private suspend fun <T> attempt(isFresh: Boolean, request: suspend (Caller) -> AccountReply<T>): AccountReply<T> =
        when (val token = auth.token(isFresh)) {
            is SignIn.Token.Current -> request(Caller(token.value, phoneId()))
            SignIn.Token.Expired -> AccountReply.Problem(AccountProblem.SignInRequired)
            SignIn.Token.Offline -> AccountReply.Problem(AccountProblem.Offline)
            SignIn.Token.Failed -> AccountReply.Problem(AccountProblem.Failed)
        }
}
