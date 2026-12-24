package com.gardeningapp.proof

import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

/** Long enough for the test to leave the app, which is when iPhones show the banner. */
private const val DELAY_SECONDS = 8.0

/** Asks for permission and, if she allows it, sends one notification a few seconds later. */
internal fun sendProofNotification(title: String, body: String) {
    val center = UNUserNotificationCenter.currentNotificationCenter()
    center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { allowed, _ ->
        if (allowed) {
            val content = UNMutableNotificationContent()
            content.setTitle(title)
            content.setBody(body)
            val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(DELAY_SECONDS, repeats = false)
            val request = UNNotificationRequest.requestWithIdentifier("proof", content, trigger)
            center.addNotificationRequest(request, withCompletionHandler = null)
        }
    }
}
