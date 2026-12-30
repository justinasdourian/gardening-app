package com.gardeningapp.data.online

/** How the latest attempt to save went. */
enum class SaveStatus {
    /** Nothing is being sent, and nothing has failed. */
    Idle,
    Saving,
    Offline,
    Failed,

    /** A newer Heirloom saved the account, so this one can't. */
    UpdateNeeded,
}
