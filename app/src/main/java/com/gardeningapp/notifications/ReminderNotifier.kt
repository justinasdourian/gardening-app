package com.gardeningapp.notifications

import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import android.os.Bundle
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.gardeningapp.R
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.components.toDayDate
import com.gardeningapp.ui.components.toShortDate
import com.gardeningapp.ui.planting.displayName
import com.gardeningapp.ui.reminders.labelRes
import java.util.concurrent.TimeUnit
import kotlinx.datetime.LocalDate

private const val REMINDER_TAG = "reminder"
private const val GROUP_TAG = "group"
private const val RESULT_TAG = "result"
private const val EXTRA_DUE = "com.gardeningapp.due"
private val ResultLifeMillis = TimeUnit.MINUTES.toMillis(5)

/** A reminder notification that is showing: the reminder and the due date it spoke of. */
data class PostedReminder(val reminderId: Long, val due: LocalDate)

/** Puts notifications on the phone and takes them off. */
class ReminderNotifier(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)
    private val intents = NotificationIntents(context)

    /** One notification each, and a summary over two or more of the same action on the same day. */
    fun post(items: List<DueNotification>, today: LocalDate, isSilent: Boolean = false) {
        if (items.isEmpty()) return
        createChannel()
        val groups = items.groupBy { groupKey(it.reminder, it.due) }
        for ((key, group) in groups) {
            val isGrouped = group.size > 1
            for (item in group) {
                show(REMINDER_TAG, item.reminder.id.toInt(), reminder(item, today, key.takeIf { isGrouped }, isSilent))
            }
            if (isGrouped) show(GROUP_TAG, key.hashCode(), summary(key, group))
        }
    }

    /** Replaces a reminder's notification with what a button did, offering Undo for 5 minutes. */
    fun showResult(item: DueNotification, text: String, undo: Bundle?) {
        createChannel()
        cancel(item.reminder.id)
        val builder = builder(item)
            .setContentText(text)
            .setTimeoutAfter(ResultLifeMillis)
            .setSilent(true)
            .setContentIntent(intents.open(item.reminder.id, item.planting.id))
        undo?.let {
            builder.addAction(0, context.getString(R.string.undo), intents.undo(item.reminder.id, it))
        }
        show(RESULT_TAG, item.reminder.id.toInt(), builder.build())
    }

    fun cancel(reminderId: Long) {
        manager.cancel(REMINDER_TAG, reminderId.toInt())
        removeEmptyGroups(without = reminderId)
    }

    fun cancelResult(reminderId: Long) {
        manager.cancel(RESULT_TAG, reminderId.toInt())
    }

    /** Takes down the reminder notifications [isCurrent] no longer stands behind, and summaries left empty. */
    fun removeStale(isCurrent: (PostedReminder) -> Boolean) {
        for (posted in manager.activeNotifications) {
            if (posted.tag != REMINDER_TAG) continue
            val due = posted.notification.extras.getString(EXTRA_DUE) ?: continue
            if (!isCurrent(PostedReminder(posted.id.toLong(), LocalDate.parse(due)))) {
                manager.cancel(REMINDER_TAG, posted.id)
            }
        }
        removeEmptyGroups()
    }

    /** [without] is one just canceled, which may still be listed. */
    private fun removeEmptyGroups(without: Long? = null) {
        val active = manager.activeNotifications
        val used = active.filter { it.tag == REMINDER_TAG && it.id.toLong() != without }
            .mapNotNull { it.notification.group }
            .toSet()
        for (posted in active) {
            if (posted.tag == GROUP_TAG && posted.notification.group !in used) manager.cancel(GROUP_TAG, posted.id)
        }
    }

    private fun reminder(item: DueNotification, today: LocalDate, group: String?, isSilent: Boolean): Notification {
        val (reminder, planting) = item
        val action = when (reminder.type) {
            ReminderType.Plant -> R.string.reminder_mark_planted
            ReminderType.Harvest -> R.string.reminder_start_harvest
            else -> R.string.reminder_mark_done
        }
        return builder(item)
            .setContentText(body(item, today))
            .setContentIntent(intents.open(reminder.id, planting.id))
            .setAutoCancel(true)
            .setSilent(isSilent)
            .setGroup(group)
            .addExtras(Bundle().apply { putString(EXTRA_DUE, item.due.toString()) })
            .addAction(0, context.getString(action), intents.done(reminder.id, item.due))
            .addAction(0, context.getString(R.string.notification_later), intents.later(reminder.id, planting.id))
            .build()
    }

    private fun builder(item: DueNotification): NotificationCompat.Builder =
        NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(
                context.getString(R.string.notification_title, item.planting.displayName, item.bedName),
            )
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setOnlyAlertOnce(true)

    private fun summary(key: String, group: List<DueNotification>): Notification {
        val reminder = group.first().reminder
        val count = group.size
        val title = when (reminder.type) {
            ReminderType.Plant -> context.resources.getQuantityString(R.plurals.todo_group_title_plant, count, count)

            ReminderType.Custom -> context.resources.getQuantityString(
                R.plurals.todo_group_title_custom,
                count,
                reminder.title.orEmpty(),
                count,
            )

            else -> context.resources.getQuantityString(
                R.plurals.todo_group_title,
                count,
                context.getString(reminder.type.labelRes),
                count,
            )
        }
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            // Android drops a bundle's title, but shows this beside the app name.
            .setSubText(title)
            .setContentIntent(intents.openApp())
            .setAutoCancel(true)
            .setGroup(key)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .build()
    }

    /** "On the day" wording is only for the day itself; early and caught-up ones name the date. */
    private fun body(item: DueNotification, today: LocalDate): String {
        val due = item.due
        val withYear = due.year != today.year
        return when (item.reminder.type) {
            ReminderType.Plant -> if (due == today) {
                context.getString(R.string.notification_plant)
            } else {
                context.getString(R.string.notification_plant_ahead, due.toDayDate(withYear))
            }

            ReminderType.Harvest -> if (due == today) {
                context.getString(R.string.notification_harvest)
            } else {
                context.getString(R.string.notification_harvest_ahead, due.toShortDate(withYear))
            }

            ReminderType.Thin -> context.getString(R.string.notification_thin)

            ReminderType.Fertilize -> context.getString(R.string.notification_fertilize)

            ReminderType.Custom -> item.reminder.title.orEmpty()
        }
    }

    private fun groupKey(reminder: Reminder, due: LocalDate) =
        "${reminder.type.stored}:${reminder.title.orEmpty()}:$due"

    private fun createChannel() {
        val channel = NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(context.getString(R.string.notification_channel))
            .build()
        manager.createNotificationChannel(channel)
    }

    // areNotificationsEnabled is false without POST_NOTIFICATIONS, which lint can't see.
    @SuppressLint("MissingPermission")
    private fun show(tag: String, id: Int, notification: Notification) {
        if (manager.areNotificationsEnabled()) manager.notify(tag, id, notification)
    }

    companion object {
        const val CHANNEL = "reminders"
    }
}
