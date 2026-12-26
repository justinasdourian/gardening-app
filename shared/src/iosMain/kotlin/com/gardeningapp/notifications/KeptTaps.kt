package com.gardeningapp.notifications

/**
 * The taps still to be answered, written where they outlast the app. iOS may stop an app it woke for a button before
 * the work is done. [add] must have written when it returns.
 */
internal interface KeptTaps {
    fun add(tap: Tap)

    /** Oldest first. */
    fun all(): List<Tap>

    fun remove(tap: Tap)
}
