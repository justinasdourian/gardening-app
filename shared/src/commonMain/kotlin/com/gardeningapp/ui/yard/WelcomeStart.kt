package com.gardeningapp.ui.yard

/** When the first-launch welcome plays. */
enum class WelcomeStart {
    /** The launch splash is still up, so nothing has started. */
    WaitForSplash,

    /** The splash has begun to leave: the welcome plays from its start. */
    Play,

    /** The activity was recreated, so the welcome has already played and shows its end. */
    ShowEnd,
}
