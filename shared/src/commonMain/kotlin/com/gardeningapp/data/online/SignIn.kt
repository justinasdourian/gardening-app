package com.gardeningapp.data.online

/** Signing in with Google, which each phone does its own way. */
interface SignIn {
    val availability: Availability

    /** Whether someone is signed in to Google on this app, which says nothing about her account with us. */
    val isSignedIn: Boolean

    /** Shows Google's account list and signs in with the one she picks. */
    suspend fun signIn(): Result

    /** Has her pick her Google account again, for something that needs a fresh sign-in. It never switches accounts. */
    suspend fun confirm(): Result

    /** A token the server accepts, refreshed when it is old or when [isFresh] asks. */
    suspend fun token(isFresh: Boolean = false): Token

    suspend fun signOut()

    /**
     * Removes the sign-in record Google's sign-in service holds, for someone who has no account. False if it
     * couldn't.
     */
    suspend fun deleteUser(): Boolean

    enum class Availability {
        Available,

        /** The phone has no Google Play services. */
        NoPlayServices,
    }

    sealed interface Result {
        data class Done(val email: String) : Result

        /** She closed Google's list. */
        data object Canceled : Result

        data object Failed : Result

        /** From [confirm]: she picked a different Google account. */
        data object WrongAccount : Result
    }

    sealed interface Token {
        data class Current(val value: String) : Token

        /** Nobody is signed in any more. */
        data object Expired : Token

        /** It couldn't be refreshed because there is no connection. */
        data object Offline : Token

        /** It couldn't be refreshed for another reason. */
        data object Failed : Token
    }
}
