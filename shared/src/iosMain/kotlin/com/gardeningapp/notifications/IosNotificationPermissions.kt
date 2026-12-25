package com.gardeningapp.notifications

import androidx.compose.runtime.Composable

/** iPhones have no reminders yet, so there is nothing to ask for. PR 7 replaces this. */
internal class IosNotificationPermissions : NotificationPermissions {
    override fun canAsk(): Boolean = false

    override fun isBlocked(): Boolean = false

    @Composable
    override fun rememberRequest(onAnswer: () -> Unit): () -> Unit = {}

    @Composable
    override fun rememberOpenSettings(): () -> Unit = {}
}
