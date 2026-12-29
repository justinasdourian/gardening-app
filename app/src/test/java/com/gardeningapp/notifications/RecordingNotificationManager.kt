package com.gardeningapp.notifications

import android.app.Notification
import android.app.NotificationManager
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowNotificationManager

/** Records the order of posts and cancels, which what is left showing can't tell apart. */
@Implements(NotificationManager::class)
class RecordingNotificationManager : ShadowNotificationManager() {
    @Implementation
    override fun notify(tag: String?, id: Int, notification: Notification) {
        calls += "notify $tag $id"
        super.notify(tag, id, notification)
    }

    @Implementation
    override fun cancel(tag: String?, id: Int) {
        calls += "cancel $tag $id"
        super.cancel(tag, id)
    }

    companion object {
        val calls = mutableListOf<String>()
    }
}
