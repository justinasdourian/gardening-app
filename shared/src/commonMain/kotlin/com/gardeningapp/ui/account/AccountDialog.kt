package com.gardeningapp.ui.account

import kotlin.time.Instant

/** The questions and short waits that show over the app while signing in or leaving. */
sealed interface AccountDialog {
    /** The phone's gardens are saved in another account. */
    data object AddCopies : AccountDialog

    /** [unsavedSince] is when its oldest unsaved change was made, and null when everything is saved. */
    data class SignOut(val unsavedSince: Instant?, val isNeverSaved: Boolean) : AccountDialog

    data object Delete : AccountDialog

    data object Deleting : AccountDialog

    data object DeleteFailed : AccountDialog

    /** She confirmed with a different Google account. */
    data object WrongAccount : AccountDialog
}

/** The full screen shown while her account loads, or in its place when it can't. */
enum class AccountLoading {
    Loading,

    /** Loaded, and this phone is taking over, so it is too late to cancel. */
    Finishing,
    Failed,
    NeedsUpdate,
}
