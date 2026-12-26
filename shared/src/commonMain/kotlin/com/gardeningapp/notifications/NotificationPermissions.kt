package com.gardeningapp.notifications

import androidx.compose.runtime.Composable

/** What the phone allows the app's reminders to do, and the ways to ask her for more. */
interface NotificationPermissions {
    /** Whether there is a permission to ask for and it isn't granted. */
    suspend fun canAsk(): Boolean

    /** Whether the phone's settings stop the app's reminders, whatever her switch in the app says. */
    suspend fun isBlocked(): Boolean

    /** Returns what shows the phone's permission question. [onAnswer] is called once she answers it. */
    @Composable
    fun rememberRequest(onAnswer: () -> Unit): () -> Unit

    /**
     * Returns what opens the app's page in the phone's notification settings. [onReturn] is called where she can
     * answer without leaving the screen, which would not otherwise say that something may have changed.
     */
    @Composable
    fun rememberOpenSettings(onReturn: () -> Unit): () -> Unit
}
