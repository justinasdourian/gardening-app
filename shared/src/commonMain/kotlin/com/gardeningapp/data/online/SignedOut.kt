package com.gardeningapp.data.online

/** Why she was signed out without asking, for the sheet that says so once. */
sealed interface SignedOut {
    /** She signed in on another phone, [model] when it has a name worth showing. */
    data class OtherPhone(val model: String?) : SignedOut

    data object Expired : SignedOut

    /** Her account was deleted, on another phone or the website. */
    data object AccountDeleted : SignedOut
}
