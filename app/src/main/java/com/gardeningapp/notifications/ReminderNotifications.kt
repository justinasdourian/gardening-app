package com.gardeningapp.notifications

import android.content.Context
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.GardenUndo
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.toBundle
import com.gardeningapp.data.toGardenUndo
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_message_save_failed
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toKotlinLocalDate
import kotlinx.datetime.toKotlinLocalDateTime
import org.jetbrains.compose.resources.getString

/**
 * Keeps the phone in step with the reminders: the alarm, what is showing, and what the notification buttons do. One
 * runs at a time. While [isSteppedAside], the garden lives in the renamed app and nothing here rings or shows.
 * [now] reads the current time and zone each call, since both can change while the app runs.
 */
class ReminderNotifications(
    private val context: Context,
    private val garden: GardenRepository,
    private val reminders: ReminderRepository,
    private val store: NotificationStore,
    private val isSteppedAside: () -> Boolean = { false },
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) {
    private val alarms = ReminderAlarms(context)
    private val notifier = ReminderNotifier(context)
    private val actions = ReminderActions(garden, reminders, store)
    private val mutex = Mutex()

    /** Syncs now and after every change to reminders, plantings or settings, until canceled. */
    suspend fun keepInSync() {
        actions.snapshots().collectLatest { sync() }
    }

    /** Takes down notifications that no longer hold and sets the next alarm. */
    suspend fun sync() = mutex.withLock { syncLocked() }

    /**
     * Runs [move], which returns whether the garden left, between other work here, and then takes down the alarm
     * and notifications. A Mark done or alarm already running finishes first.
     */
    suspend fun stepAside(move: () -> Boolean): Boolean = mutex.withLock {
        move().also { hasMoved -> if (hasMoved) quiet() }
    }

    private suspend fun quiet() {
        alarms.cancel()
        notifier.cancelAll()
        store.setArmedAt(null)
    }

    /** The alarm rang: posts what is due. */
    suspend fun run() = mutex.withLock {
        if (isSteppedAside()) return@withLock quiet()
        val time = now().toLocalDateTime().toKotlinLocalDateTime()
        val last = store.lastRun()
        val snapshot = actions.snapshots().first()
        // Before posting: a repeat's new round would otherwise update the old notification, which stays quiet.
        removeStale(snapshot, time.date)
        notifier.post(NotificationPlan.toPost(snapshot, last, time), time.date)
        val upTo = NotificationPlan.dayUpTo(time)
        store.setLastRun(if (last == null) upTo else maxOf(last, upTo).coerceAtMost(time.date))
        store.setArmedAt(null)
        syncLocked()
    }

    /**
     * Mark done, Mark planted or Start harvest, tapped on a notification that spoke of [posted]: records today.
     */
    suspend fun markDone(reminderId: Long, posted: LocalDate) = mutex.withLock {
        if (isSteppedAside()) return@withLock quiet()
        when (val outcome = actions.markDone(reminderId, posted, today())) {
            DoneOutcome.Answered -> {
                notifier.cancel(reminderId)
                return@withLock
            }

            is DoneOutcome.Done ->
                notifier.showResult(outcome.item, outcome.item.reminder.type.doneText(), outcome.undo.toBundle())

            is DoneOutcome.Failed ->
                notifier.showResult(outcome.item, getString(Res.string.reminder_message_save_failed), undo = null)
        }
        syncLocked()
    }

    /** Undo on a result notification. The reminder's notification comes back, quietly. */
    suspend fun undo(reminderId: Long, undo: GardenUndo) = mutex.withLock {
        if (isSteppedAside()) return@withLock quiet()
        val today = today()
        val item = actions.undo(reminderId, undo, today)
        notifier.cancelResult(reminderId)
        item?.let { notifier.post(listOf(it), today, isSilent = true) }
        syncLocked()
    }

    /** [undo] with the extras an Undo button carried. */
    suspend fun undo(reminderId: Long, extras: android.os.Bundle) = undo(reminderId, extras.toGardenUndo())

    private fun today(): LocalDate = now().toLocalDate().toKotlinLocalDate()

    private suspend fun syncLocked() {
        if (isSteppedAside()) return quiet()
        val time = now()
        val local = time.toLocalDateTime().toKotlinLocalDateTime()
        val today = local.date
        val snapshot = actions.snapshots().first()
        val last = store.lastRun() ?: today.minusDays(1).also { store.setLastRun(it) }
        removeStale(snapshot, today)
        val next = NotificationPlan.nextAlarm(snapshot, last, store.armedAt(), local)
        if (next == null) alarms.cancel() else alarms.set(next.toJavaLocalDateTime().atZone(time.zone).toInstant())
        store.setArmedAt(next)
        store.skipQuietDays(snapshot, last, today)
    }

    private fun removeStale(snapshot: NotificationSnapshot, today: LocalDate) {
        notifier.removeStale { NotificationPlan.isCurrent(snapshot, it.reminderId, it.due, today) }
    }
}
