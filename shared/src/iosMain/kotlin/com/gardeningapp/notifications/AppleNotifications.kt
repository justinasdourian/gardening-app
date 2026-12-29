package com.gardeningapp.notifications

import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNNotificationTrigger
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

/**
 * The real [PhoneNotifications]. [debugDelaySeconds], when above zero, shows every scheduled notification that soon,
 * so that a test needn't wait for 10 AM.
 */
internal class AppleNotifications(private val debugDelaySeconds: Int) : PhoneNotifications {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun access(): NotificationAccess = suspendCoroutine { continuation ->
        center.getNotificationSettingsWithCompletionHandler { settings ->
            continuation.resume(
                when (settings?.authorizationStatus) {
                    UNAuthorizationStatusNotDetermined -> NotificationAccess.NotAsked
                    UNAuthorizationStatusAuthorized, UNAuthorizationStatusProvisional -> NotificationAccess.Allowed
                    else -> NotificationAccess.Denied
                },
            )
        }
    }

    override suspend fun requestAccess(): Unit = suspendCoroutine { continuation ->
        val options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound
        center.requestAuthorizationWithOptions(options) { _, _ -> continuation.resume(Unit) }
    }

    override suspend fun pending(): List<IosNotification> = suspendCoroutine { continuation ->
        center.getPendingNotificationRequestsWithCompletionHandler { requests ->
            continuation.resume(requests.orEmpty().mapNotNull { (it as? UNNotificationRequest)?.toNotification() })
        }
    }

    override suspend fun delivered(): List<IosNotification> = suspendCoroutine { continuation ->
        center.getDeliveredNotificationsWithCompletionHandler { shown ->
            continuation.resume(shown.orEmpty().mapNotNull { (it as? UNNotification)?.request?.toNotification() })
        }
    }

    override suspend fun add(notification: IosNotification): Unit = suspendCoroutine { continuation ->
        val request = UNNotificationRequest.requestWithIdentifier(
            notification.id,
            content(notification),
            notification.at?.let(::trigger),
        )
        center.addNotificationRequest(request) { error ->
            if (error != null) println("Couldn't add ${notification.id}: ${error.localizedDescription}")
            continuation.resume(Unit)
        }
    }

    override fun removePending(ids: List<String>) {
        center.removePendingNotificationRequestsWithIdentifiers(ids)
    }

    override fun removeDelivered(ids: List<String>) {
        center.removeDeliveredNotificationsWithIdentifiers(ids)
    }

    private fun content(notification: IosNotification): UNMutableNotificationContent {
        val content = UNMutableNotificationContent()
        content.setTitle(notification.title)
        content.setBody(notification.body)
        notification.category?.let { content.setCategoryIdentifier(it.identifier) }
        notification.thread?.let { content.setThreadIdentifier(it) }
        if (notification.isQuiet) {
            content.setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive)
        } else {
            content.setSound(UNNotificationSound.defaultSound())
        }
        content.setUserInfo(userInfo(notification))
        return content
    }

    private fun userInfo(notification: IosNotification): Map<Any?, *> = buildMap {
        put(REMINDER_ID, notification.reminderId.toString())
        put(PLANTING_ID, notification.plantingId.toString())
        put(DUE, notification.due.toString())
        notification.at?.let { put(AT, it.toString()) }
        notification.undo?.let { put(UNDO, it) }
    }

    /** A calendar time with no time zone, so 10 AM means 10 AM wherever she is. */
    private fun trigger(at: LocalDateTime): UNNotificationTrigger {
        if (debugDelaySeconds > 0) {
            return UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(debugDelaySeconds.toDouble(), false)
        }
        val components = NSDateComponents()
        components.year = at.year.toLong()
        components.month = at.month.number.toLong()
        components.day = at.day.toLong()
        components.hour = at.hour.toLong()
        components.minute = at.minute.toLong()
        return UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components, repeats = false)
    }

    companion object {
        private const val REMINDER_ID = "reminderId"
        private const val PLANTING_ID = "plantingId"
        private const val DUE = "due"
        private const val AT = "at"
        private const val UNDO = "undo"

        /** Reads back what [add] wrote, or null for a request that isn't one of ours. */
        fun UNNotificationRequest.toNotification(): IosNotification? {
            val content = content
            val info = content.userInfo
            val category = ReminderCategory.entries.firstOrNull { it.identifier == content.categoryIdentifier }
            return IosNotification(
                id = identifier,
                title = content.title,
                body = content.body,
                category = category,
                thread = content.threadIdentifier.ifEmpty { null },
                reminderId = (info[REMINDER_ID] as? String)?.toLongOrNull() ?: return null,
                plantingId = (info[PLANTING_ID] as? String)?.toLongOrNull() ?: return null,
                due = (info[DUE] as? String)?.let(LocalDate::parse) ?: return null,
                at = (info[AT] as? String)?.let(LocalDateTime::parse),
                isQuiet = content.interruptionLevel ==
                    UNNotificationInterruptionLevel.UNNotificationInterruptionLevelPassive,
                undo = info[UNDO] as? String,
            )
        }
    }
}
