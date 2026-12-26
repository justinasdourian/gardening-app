package com.gardeningapp.notifications

import com.gardeningapp.AppContainer
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.gardenUndoFromJson
import com.gardeningapp.data.toJson
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_message_save_failed
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSLog

/**
 * Keeps an iPhone in step with the reminders: what is scheduled, what is showing, and what the notification buttons
 * do. One runs at a time. [kept] holds taps until they are answered. [container] is read when needed, so that a database that won't open is caught, and
 * [keepAwake] asks iOS for time to finish and returns what gives it back.
 */
internal class IosReminderNotifications(
    private val phone: PhoneNotifications,
    private val kept: KeptTaps,
    private val container: () -> AppContainer,
    private val now: () -> LocalDateTime,
    private val keepAwake: () -> () -> Unit,
) {
    private val mutex = Mutex()

    /** Syncs now and after every change to reminders, plantings or settings, until canceled. */
    suspend fun keepInSync() {
        actions().snapshots().conflate().collect { sync() }
    }

    /** Brings what is scheduled and showing up to date. */
    suspend fun sync() = locked { syncLocked() }

    /** The app came to the front: what the buttons said comes down. */
    suspend fun onFront() = locked {
        phone.removeDelivered(phone.delivered().map { it.id }.filter { it.startsWith(IosNotification.RESULT) })
        // After the clearing, so what an unanswered tap comes to stays for her to see.
        answerKeptLocked()
        syncLocked()
    }

    /**
     * Writes down a button tapped on [tapped]. Call it as soon as iOS hands the tap over, before anything iOS could
     * stop the app during, then [answerKept].
     */
    fun keep(button: Tap.Button, tapped: IosNotification) = kept.add(Tap(button, tapped, now()))

    /** Does what the kept taps ask, oldest first. */
    suspend fun answerKept() = locked { answerKeptLocked() }

    private suspend fun answerKeptLocked() {
        for (tap in kept.all()) {
            when (tap.button) {
                Tap.Button.Done -> markDone(tap.notification, tap.at.date)
                Tap.Button.Undo -> undo(tap.notification)
            }
            kept.remove(tap)
        }
    }

    /** Mark done, Mark planted or Start harvest, recorded on [day], when it was tapped. */
    private suspend fun markDone(tapped: IosNotification, day: LocalDate) = answer(tapped) {
        NSLog("HLDBG markDone locked")
        val time = now()
        // Counts what has shown before the answer changes what was due.
        ahead().settle(actions().snapshots().first(), time)
        val result = actions().markDone(tapped.reminderId, tapped.due, day)
        NSLog("HLDBG outcome ${result::class.simpleName}")
        when (val outcome = result) {
            DoneOutcome.Answered -> removeShowing(tapped.reminderId)

            is DoneOutcome.Done -> showResult(
                outcome.item,
                outcome.item.reminder.type.doneText(),
                outcome.undo.toJson(),
            )

            is DoneOutcome.Failed ->
                showResult(outcome.item, getString(Res.string.reminder_message_save_failed), undo = null)
        }
        syncLocked()
    }

    /** Undo, tapped on the result [tapped]. The reminder's notification comes back, quietly. */
    private suspend fun undo(tapped: IosNotification) = answer(tapped) {
        val undo = tapped.undo ?: return@answer
        val today = now().date
        val item = actions().undo(tapped.reminderId, gardenUndoFromJson(undo), today)
        phone.removeDelivered(listOf(IosNotification.resultId(tapped.reminderId)))
        syncLocked()
        // After the sync, so it isn't taken for one that is no longer planned.
        if (item != null && isShowing()) phone.add(reminder(item, today).copy(isQuiet = true))
    }

    private suspend fun syncLocked() {
        val time = now()
        val snapshot = actions().snapshots().first()
        ahead().settle(snapshot, time)
        val planned = ahead().plan(snapshot, time)
        val shown = phone.delivered().filter { it.id.startsWith(IosNotification.REMINDER) }
        val (current, stale) = shown.partition {
            NotificationPlan.isCurrent(snapshot, it.reminderId, it.due, time.date)
        }
        phone.removeDelivered(stale.map { it.id })
        // One already showing is left out, so that flying west can't show it twice.
        val showing = current.map { it.id }.toSet()
        val wanted = if (isShowing()) {
            planned.map { reminder(it.item, it.at.date).copy(at = it.at) }.filter { it.id !in showing }
        } else {
            emptyList()
        }
        schedule(wanted)
    }

    /** Changes only what differs, and never clears the list first, so a sync cut short loses little. */
    private suspend fun schedule(wanted: List<IosNotification>) {
        val pending = phone.pending().filter { it.id.startsWith(IosNotification.REMINDER) && it.at != null }
        val ids = wanted.map { it.id }.toSet()
        phone.removePending(pending.map { it.id }.filter { it !in ids })
        wanted.filter { it !in pending }.forEach { phone.add(it) }
        val held = phone.pending().map { it.id }.toSet()
        wanted.filter { it.id !in held }.forEach { phone.add(it) }
    }

    private suspend fun isShowing(): Boolean = phone.access() == NotificationAccess.Allowed

    private suspend fun reminder(item: DueNotification, shownOn: LocalDate) = IosNotification(
        id = IosNotification.reminderId(item.reminder.id, item.due),
        title = item.notificationTitle(),
        body = item.notificationBody(shownOn),
        category = when (item.reminder.type) {
            ReminderType.Plant -> ReminderCategory.Plant
            ReminderType.Harvest -> ReminderCategory.Harvest
            else -> ReminderCategory.Task
        },
        thread = item.groupKey,
        reminderId = item.reminder.id,
        plantingId = item.planting.id,
        due = item.due,
    )

    private suspend fun showResult(item: DueNotification, text: String, undo: String?) {
        removeShowing(item.reminder.id)
        phone.add(
            reminder(item, item.due).copy(
                id = IosNotification.resultId(item.reminder.id),
                body = text,
                category = ReminderCategory.Result.takeIf { undo != null },
                thread = null,
                isQuiet = true,
                undo = undo,
            ),
        )
    }

    private suspend fun removeShowing(reminderId: Long) {
        val ids = phone.delivered()
            .filter { it.reminderId == reminderId && it.id.startsWith(IosNotification.REMINDER) }
            .map { it.id }
        phone.removeDelivered(ids)
    }

    private fun actions(): ReminderActions =
        container().let { ReminderActions(it.repository, it.reminders, it.notificationStore) }

    private fun ahead() = AheadSchedule(container().notificationStore)

    private suspend fun locked(block: suspend () -> Unit) = mutex.withLock {
        val release = keepAwake()
        try {
            block()
        } finally {
            release()
        }
    }

    /** Runs what a button does. Whatever goes wrong, she is told rather than the app crashing. */
    private suspend fun answer(tapped: IosNotification, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            println("A notification button failed: $e")
            NSLog("HLDBG failed ${e::class.simpleName}")
            phone.add(
                tapped.copy(
                    id = IosNotification.resultId(tapped.reminderId),
                    body = getString(Res.string.reminder_message_save_failed),
                    category = null,
                    thread = null,
                    at = null,
                    isQuiet = true,
                    undo = null,
                ),
            )
        }
    }
}
