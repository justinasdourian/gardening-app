package com.gardeningapp.notifications

import android.content.Context
import com.gardeningapp.R
import com.gardeningapp.data.AreaOverlapException
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.ReminderUndo
import com.gardeningapp.data.toBundle
import com.gardeningapp.data.toReminderUndo
import com.gardeningapp.ui.components.toDayDate
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the phone in step with the reminders: the alarm, what is showing, and what the notification buttons do. One
 * runs at a time. [now] reads the current time and zone each call, since both can change while the app runs.
 */
class ReminderNotifications(
    private val context: Context,
    private val garden: GardenRepository,
    private val reminders: ReminderRepository,
    private val store: NotificationStore,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) {
    private val alarms = ReminderAlarms(context)
    private val notifier = ReminderNotifier(context)
    private val mutex = Mutex()

    /** Syncs now and after every change to reminders, plantings or settings, until canceled. */
    suspend fun keepInSync() {
        snapshots().collectLatest { sync() }
    }

    /** Takes down notifications that no longer hold and sets the next alarm. */
    suspend fun sync() = mutex.withLock { syncLocked() }

    /** The alarm rang: posts what is due. */
    suspend fun run() = mutex.withLock {
        val time = now().toLocalDateTime()
        val last = store.lastRun()
        val snapshot = snapshots().first()
        // Before posting: a repeat's new round would otherwise update the old notification, which stays quiet.
        removeStale(snapshot, time.toLocalDate())
        notifier.post(NotificationPlan.toPost(snapshot, last, time), time.toLocalDate())
        val upTo = NotificationPlan.dayUpTo(time)
        store.setLastRun(if (last == null) upTo else maxOf(last, upTo).coerceAtMost(time.toLocalDate()))
        store.setArmedAt(null)
        syncLocked()
    }

    /**
     * Mark done, Mark planted or Start harvest, tapped on a notification that spoke of [posted]: records today.
     */
    suspend fun markDone(reminderId: Long, posted: LocalDate) = mutex.withLock {
        val today = now().toLocalDate()
        val item = itemFor(reminderId, today)?.takeUnless { isAnsweredSince(it.reminder, posted) }
        if (item == null) {
            notifier.cancel(reminderId)
            return@withLock
        }
        try {
            val undo = reminders.markDone(listOf(reminderId), today, today)
            notifier.showResult(item, doneText(item, today), undo.toBundle())
        } catch (e: IllegalArgumentException) {
            // A day now before the planted date, after flying west.
            notifier.showResult(item, context.getString(R.string.reminder_message_save_failed), undo = null)
        } catch (e: IllegalStateException) {
            notifier.showResult(item, context.getString(R.string.reminder_message_save_failed), undo = null)
        }
        syncLocked()
    }

    /** Undo on a result notification. The reminder's notification comes back, quietly. */
    suspend fun undo(reminderId: Long, undo: ReminderUndo) = mutex.withLock {
        val today = now().toLocalDate()
        try {
            reminders.undo(undo)
            notifier.cancelResult(reminderId)
            itemFor(reminderId, today)?.let { notifier.post(listOf(it), today, isSilent = true) }
        } catch (e: AreaOverlapException) {
            notifier.cancelResult(reminderId)
        } catch (e: IllegalStateException) {
            // Cleared since, so there is nothing to bring back.
            notifier.cancelResult(reminderId)
        }
        syncLocked()
    }

    /** [undo] with the extras an Undo button carried. */
    suspend fun undo(reminderId: Long, extras: android.os.Bundle) = undo(reminderId, extras.toReminderUndo())

    private suspend fun syncLocked() {
        val time = now()
        val local = time.toLocalDateTime()
        val today = local.toLocalDate()
        val snapshot = snapshots().first()
        val last = store.lastRun() ?: today.minusDays(1).also { store.setLastRun(it) }
        removeStale(snapshot, today)
        val next = NotificationPlan.nextAlarm(snapshot, last, store.armedAt(), local)
        if (next == null) alarms.cancel() else alarms.set(next.atZone(time.zone).toInstant())
        store.setArmedAt(next)
        skipQuietDays(snapshot, last, today)
    }

    /**
     * Records yesterday as run when nothing is waiting to catch up, so a date that is added or switched on after it
     * passed never notifies.
     */
    private suspend fun skipQuietDays(snapshot: NotificationSnapshot, last: LocalDate, today: LocalDate) {
        val yesterday = today.minusDays(1)
        if (last >= yesterday) return
        val waiting = NotificationPlan.toPost(snapshot, last, yesterday.atTime(NotificationPlan.TIME))
        if (waiting.isEmpty()) store.setLastRun(yesterday)
    }

    private fun removeStale(snapshot: NotificationSnapshot, today: LocalDate) {
        notifier.removeStale { NotificationPlan.isCurrent(snapshot, it.reminderId, it.due, today) }
    }

    /**
     * A repeat has only moved on once answered, so it still looks current. Its stored date being past [posted] says
     * it was answered; a round that merely rolled over leaves the stored date behind.
     */
    private fun isAnsweredSince(reminder: Reminder, posted: LocalDate): Boolean = reminder.type != ReminderType.Plant &&
        reminder.type != ReminderType.Harvest &&
        reminder.dueDate?.let { it > posted } == true

    private fun snapshots(): Flow<NotificationSnapshot> = combine(
        store.isOn,
        reminders.observeReminders(),
        garden.observeYardPlantings(),
        garden.observeYard(),
        reminders.settings.observeUsual(),
    ) { isOn, reminders, plantings, beds, usual ->
        NotificationSnapshot(
            isOn = isOn,
            reminders = reminders,
            plantings = plantings.associateBy { it.id },
            bedNames = beds.associate { it.id to it.name },
            usual = usual,
        )
    }

    /** The notification a button belongs to, or null once its reminder is answered or gone. */
    private suspend fun itemFor(reminderId: Long, today: LocalDate): DueNotification? {
        val snapshot = snapshots().first()
        val reminder = snapshot.reminders.firstOrNull { it.id == reminderId } ?: return null
        val planting = snapshot.plantings[reminder.plantingId] ?: return null
        val due = com.gardeningapp.data.ReminderSchedule.dueOn(reminder, planting, today) ?: return null
        if (!NotificationPlan.isCurrent(snapshot, reminderId, due, today)) return null
        return DueNotification(reminder, planting, snapshot.bedNames[planting.bedId].orEmpty(), due)
    }

    private suspend fun doneText(item: DueNotification, today: LocalDate): String = when (item.reminder.type) {
        ReminderType.Plant -> context.getString(R.string.notification_planted)

        ReminderType.Harvest -> context.getString(R.string.notification_harvest_started)

        else -> {
            val after = reminders.observeReminders().first().firstOrNull { it.id == item.reminder.id }
            val next = after?.dueDate?.takeIf { after.everyDays != null && !after.isFinished }
            if (next == null) {
                context.getString(R.string.notification_done)
            } else {
                context.getString(R.string.notification_done_next, next.toDayDate(next.year != today.year))
            }
        }
    }
}
