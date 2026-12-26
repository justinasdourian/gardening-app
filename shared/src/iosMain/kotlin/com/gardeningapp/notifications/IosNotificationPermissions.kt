package com.gardeningapp.notifications

import androidx.compose.runtime.Composable
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString

/** [NotificationPermissions] on an iPhone, where she is asked once and then only iOS Settings can change it. */
internal class IosNotificationPermissions(
    private val phone: PhoneNotifications,
    private val onAnswered: suspend () -> Unit,
) : NotificationPermissions {
    override suspend fun canAsk(): Boolean = phone.access() == NotificationAccess.NotAsked

    override suspend fun isBlocked(): Boolean = phone.access() != NotificationAccess.Allowed

    @Composable
    override fun rememberRequest(onAnswer: () -> Unit): () -> Unit = { ask(onAnswer) }

    @Composable
    override fun rememberOpenSettings(onReturn: () -> Unit): () -> Unit = {
        MainScope().launch {
            // Before Apple's question, iOS Settings has no Notifications switch for the app, so ask it instead.
            if (canAsk()) ask(onReturn) else openSettings()
        }
    }

    // Not the screen's scope, which may be gone before she answers.
    private fun ask(onAnswer: () -> Unit) {
        MainScope().launch {
            phone.requestAccess()
            onAnswered()
            onAnswer()
        }
    }

    private fun openSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenNotificationSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}
