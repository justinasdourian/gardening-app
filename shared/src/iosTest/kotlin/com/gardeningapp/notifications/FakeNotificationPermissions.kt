package com.gardeningapp.notifications

import androidx.compose.runtime.Composable

internal object FakeNotificationPermissions : NotificationPermissions {
    override suspend fun canAsk(): Boolean = false

    override suspend fun isBlocked(): Boolean = false

    @Composable
    override fun rememberRequest(onAnswer: () -> Unit): () -> Unit = {}

    @Composable
    override fun rememberOpenSettings(onReturn: () -> Unit): () -> Unit = {}
}
