package com.gardeningapp.data.online

/** Signing in with Google, which each phone does its own way. */
interface SignIn {
    val availability: Availability

    /** Whether someone is signed in to Google on this app, which says nothing about her account with us. */
    val isSignedIn: Boolean

    /** Shows Google's account list and signs in with the one she picks. */
    suspend fun signIn(): Result

    /** A token the server accepts, refreshed when it is old. */
    suspend fun token(): Token

    suspend fun signOut()

    /** Removes the sign-in record Google's sign-in service just made, for someone who ends up with no account. */
    suspend fun deleteUser()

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
    }

    sealed interface Token {
        data class Current(val value: String) : Token

        /** Nobody is signed in any more. */
        data object Expired : Token

        /** It couldn't be refreshed, such as with no connection. */
        data object Offline : Token
    }
}
