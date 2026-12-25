package com.gardeningapp.notifications

import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.notification_done
import com.gardeningapp.shared.resources.notification_fertilize
import com.gardeningapp.shared.resources.notification_harvest
import com.gardeningapp.shared.resources.notification_harvest_ahead
import com.gardeningapp.shared.resources.notification_harvest_started
import com.gardeningapp.shared.resources.notification_plant
import com.gardeningapp.shared.resources.notification_plant_ahead
import com.gardeningapp.shared.resources.notification_planted
import com.gardeningapp.shared.resources.notification_thin
import com.gardeningapp.shared.resources.notification_title
import com.gardeningapp.shared.resources.reminder_mark_done
import com.gardeningapp.shared.resources.reminder_mark_planted
import com.gardeningapp.shared.resources.reminder_start_harvest
import com.gardeningapp.ui.components.toDayDate
import com.gardeningapp.ui.components.toShortDate
import com.gardeningapp.ui.planting.displayName
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

// The words on a notification, the same on both phones.

/** Notifications for the same action on the same day share it, so a phone can stack them. */
val DueNotification.groupKey: String get() = "${reminder.type.stored}:${reminder.title.orEmpty()}:$due"

suspend fun DueNotification.notificationTitle(): String =
    getString(Res.string.notification_title, planting.displayName, bedName)

/** [shownOn] is the day it will be read: "on the day" wording is only for the day itself. */
suspend fun DueNotification.notificationBody(shownOn: LocalDate): String {
    val withYear = due.year != shownOn.year
    return when (reminder.type) {
        ReminderType.Plant -> if (due == shownOn) {
            getString(Res.string.notification_plant)
        } else {
            getString(Res.string.notification_plant_ahead, due.toDayDate(withYear))
        }

        ReminderType.Harvest -> if (due == shownOn) {
            getString(Res.string.notification_harvest)
        } else {
            getString(Res.string.notification_harvest_ahead, due.toShortDate(withYear))
        }

        ReminderType.Thin -> getString(Res.string.notification_thin)

        ReminderType.Fertilize -> getString(Res.string.notification_fertilize)

        ReminderType.Custom -> reminder.title.orEmpty()
    }
}

/** The name of the button that answers a reminder of this type. */
val ReminderType.actionRes: StringResource
    get() = when (this) {
        ReminderType.Plant -> Res.string.reminder_mark_planted
        ReminderType.Harvest -> Res.string.reminder_start_harvest
        else -> Res.string.reminder_mark_done
    }

/** What the button did, shown in the reminder's place. */
suspend fun ReminderType.doneText(): String = getString(
    when (this) {
        ReminderType.Plant -> Res.string.notification_planted
        ReminderType.Harvest -> Res.string.notification_harvest_started
        else -> Res.string.notification_done
    },
)
