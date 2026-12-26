package com.gardeningapp.notifications

import com.gardeningapp.notifications.AppleNotifications.Companion.toNotification
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.notification_later
import com.gardeningapp.shared.resources.reminder_mark_done
import com.gardeningapp.shared.resources.reminder_mark_planted
import com.gardeningapp.shared.resources.reminder_start_harvest
import com.gardeningapp.shared.resources.undo
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSLog
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationActionOptionForeground
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationDefaultActionIdentifier
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject

private const val DONE = "done"
private const val LATER = "later"
private const val UNDO = "undo"

/**
 * What iOS calls when a notification is tapped, or arrives while the app is open. [onOpen] shows a planting. It must
 * be set as the center's delegate before launch finishes, and the center doesn't keep it alive. [keepAwake] asks iOS
 * for time to finish and returns what gives it back.
 */
internal class NotificationResponder(
    private val notifications: IosReminderNotifications,
    private val keepAwake: () -> () -> Unit,
    private val onOpen: (PlantingLink) -> Unit,
) : NSObject(),
    UNUserNotificationCenterDelegateProtocol {
    fun register() {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.delegate = this
        NSLog("HLDBG delegate set")
        MainScope().launch { center.setNotificationCategories(categories()) }
    }

    /** iOS shows nothing while the app is open unless asked to. */
    @ObjCSignatureOverride
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) {
        val isQuiet = willPresentNotification.request.toNotification()?.isQuiet == true
        withCompletionHandler(
            if (isQuiet) {
                UNNotificationPresentationOptionList
            } else {
                UNNotificationPresentationOptionBanner or
                    UNNotificationPresentationOptionList or
                    UNNotificationPresentationOptionSound
            },
        )
    }

    @ObjCSignatureOverride
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        didReceiveNotificationResponse: UNNotificationResponse,
        withCompletionHandler: () -> Unit,
    ) {
        val tapped = didReceiveNotificationResponse.notification.request.toNotification()
        val action = didReceiveNotificationResponse.actionIdentifier
        // Asked for now, not when the work starts: iOS soon slows an app it woke for a button to a crawl, and may
        // stop it with the tap still waiting its turn.
        val release = keepAwake()
        NSLog("HLDBG received $action tapped=${tapped?.id}")
        // Written down before the work is handed on, which can outlast the time iOS gives.
        val button = when (action) {
            DONE -> Tap.Button.Done
            UNDO -> Tap.Button.Undo
            else -> null
        }
        if (tapped != null && button != null) notifications.keep(button, tapped)
        // Off the main thread, which iOS can keep busy for longer than a woken app has.
        CoroutineScope(Dispatchers.Default).launch {
            NSLog("HLDBG handling $action")
            if (tapped != null && button != null) notifications.answerKept()
            withContext(Dispatchers.Main) {
                if (tapped != null) {
                    when (action) {
                        LATER -> onOpen(PlantingLink(tapped.plantingId, tapped.reminderId))
                        UNNotificationDefaultActionIdentifier -> onOpen(PlantingLink(tapped.plantingId))
                    }
                }
                // Only now may iOS put the app back to sleep.
                NSLog("HLDBG done $action")
                withCompletionHandler()
                release()
            }
        }
    }

    private suspend fun categories(): Set<UNNotificationCategory> {
        val later = action(LATER, getString(Res.string.notification_later), UNNotificationActionOptionForeground)
        val done = mapOf(
            ReminderCategory.Plant to Res.string.reminder_mark_planted,
            ReminderCategory.Harvest to Res.string.reminder_start_harvest,
            ReminderCategory.Task to Res.string.reminder_mark_done,
        ).map { (category, title) -> category(category, listOf(action(DONE, getString(title)), later)) }
        val result = category(ReminderCategory.Result, listOf(action(UNDO, getString(Res.string.undo))))
        return (done + result).toSet()
    }

    private fun action(identifier: String, title: String, options: ULong = 0u) =
        UNNotificationAction.actionWithIdentifier(identifier, title, options)

    private fun category(category: ReminderCategory, actions: List<UNNotificationAction>) =
        UNNotificationCategory.categoryWithIdentifier(category.identifier, actions, emptyList<Any>(), 0u)
}
