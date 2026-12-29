package com.gardeningapp.notifications

/** Whether iOS lets the app notify, or hasn't asked her yet. */
internal enum class NotificationAccess { NotAsked, Denied, Allowed }

/**
 * Apple's notification center, behind an interface because the real one needs an app around it and crashes in tests.
 */
internal interface PhoneNotifications {
    suspend fun access(): NotificationAccess

    /** Shows Apple's question, which it only ever does once. */
    suspend fun requestAccess()

    /** Scheduled and not yet shown. */
    suspend fun pending(): List<IosNotification>

    /** Still showing in Notification Center. */
    suspend fun delivered(): List<IosNotification>

    /** Schedules or shows [notification], replacing one with the same id. */
    suspend fun add(notification: IosNotification)

    fun removePending(ids: List<String>)

    fun removeDelivered(ids: List<String>)
}
