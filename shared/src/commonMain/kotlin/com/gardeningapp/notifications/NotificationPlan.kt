package com.gardeningapp.notifications

import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil

/** The rules of when to notify, in plain Kotlin. See docs/decisions/reminders.md. */
object NotificationPlan {
    /** Notifications arrive around this hour, local time. */
    val TIME: LocalTime = LocalTime(10, 0)

    /** A run catches up this many days it missed, such as while the phone was off. */
    const val LOOK_BACK_DAYS = 3L

    const val MAX_PER_RUN = 40

    /** iOS keeps at most 64 scheduled notifications for an app. */
    const val MAX_AHEAD = 60

    /** A last run this far ahead of today means the clock was wrong then, so it is ignored. */
    private const val CLOCK_SLACK_DAYS = 2L

    /** The last day whose run has had its time as of [now]. */
    fun dayUpTo(now: LocalDateTime): LocalDate = if (now.time < TIME) now.date.minusDays(1) else now.date

    /**
     * What a run at [now] posts: each reminder whose notify day is after [lastRun] and up to today, looking back
     * [LOOK_BACK_DAYS] days at most. A repeat posts only its newest round. At most [MAX_PER_RUN], newest first.
     */
    fun toPost(snapshot: NotificationSnapshot, lastRun: LocalDate?, now: LocalDateTime): List<DueNotification> {
        val upTo = dayUpTo(now)
        val after = after(lastRun, upTo, now.date)
        return candidates(snapshot).mapNotNull { (reminder, planting) ->
            latestDue(reminder, planting, after, upTo)?.let { due ->
                DueNotification(reminder, planting, snapshot.bedNames[planting.bedId].orEmpty(), due)
            }
        }.sortedWith(compareByDescending<DueNotification> { it.due }.thenBy { it.reminder.id })
            .take(MAX_PER_RUN)
    }

    /**
     * The next [limit] notifications from [now] and when each shows, found by running the rules above forward one
     * alarm at a time, for a phone that has to schedule them ahead.
     */
    fun upcoming(
        snapshot: NotificationSnapshot,
        lastRun: LocalDate?,
        now: LocalDateTime,
        limit: Int = MAX_AHEAD,
    ): List<PlannedNotification> {
        val planned = mutableListOf<PlannedNotification>()
        var last = lastRun
        var time = now
        while (planned.size < limit) {
            val next = nextAlarm(snapshot, last, armedAt = null, now = time) ?: break
            planned += toPost(snapshot, last, next).map { PlannedNotification(next, it) }
            last = next.date
            time = next
        }
        return planned.take(limit)
    }

    /**
     * When the next alarm should ring, or null for never. It is [TIME] on the next day with something to notify.
     * When the alarm set for [armedAt] is overdue and never ran, such as after a restart, it is [now], so that
     * changing something in the app never pushes today's notifications to tomorrow.
     */
    fun nextAlarm(
        snapshot: NotificationSnapshot,
        lastRun: LocalDate?,
        armedAt: LocalDateTime?,
        now: LocalDateTime,
    ): LocalDateTime? {
        val today = now.date
        val isPastTime = now.time >= TIME
        val last = settledRun(lastRun, today)
        val isOverdue = isPastTime && armedAt != null && armedAt <= now && last < armedAt.date
        if (isOverdue && toPost(snapshot, last, now).isNotEmpty()) return now
        val first = if (isPastTime) today.plusDays(1) else today
        val after = after(last, first, today)
        val day = candidates(snapshot).mapNotNull { (reminder, planting) ->
            nextDue(reminder, planting, after)?.let { it.minusDays(reminder.daysBefore) }
        }.minOrNull() ?: return null
        return maxOf(day, first).atTime(TIME)
    }

    /**
     * Whether a notification posted for [reminderId] due on [due] still says something true: the reminder is still
     * waiting on that date. Turning notifications off doesn't take back ones already posted.
     */
    fun isCurrent(snapshot: NotificationSnapshot, reminderId: Long, due: LocalDate, today: LocalDate): Boolean {
        val reminder = snapshot.reminders.firstOrNull { it.id == reminderId } ?: return false
        val planting = snapshot.plantings[reminder.plantingId] ?: return false
        return isWaiting(reminder, planting, snapshot.usual) &&
            ReminderSchedule.dueOn(reminder, planting, today) == due
    }

    /** The last run that counts, standing in for yesterday before the first one so past dates never notify. */
    private fun settledRun(lastRun: LocalDate?, today: LocalDate): LocalDate = when {
        lastRun == null -> today.minusDays(1)
        lastRun > today.plusDays(CLOCK_SLACK_DAYS) -> today.minusDays(1)
        else -> lastRun
    }

    private fun after(lastRun: LocalDate?, upTo: LocalDate, today: LocalDate): LocalDate =
        maxOf(settledRun(lastRun, today), upTo.minusDays(LOOK_BACK_DAYS + 1))

    private fun candidates(snapshot: NotificationSnapshot): List<Pair<Reminder, Planting>> {
        if (!snapshot.isOn) return emptyList()
        val isPlantOn = (snapshot.usual[ReminderType.Plant] ?: UsualReminder.default(ReminderType.Plant)).isOn
        return snapshot.reminders.mapNotNull { reminder ->
            val planting = snapshot.plantings[reminder.plantingId]?.takeIf { it.isNotifying }
            planting
                ?.takeIf { isWaiting(reminder, it, snapshot.usual) }
                ?.takeIf { reminder.type != ReminderType.Plant || isPlantOn }
                ?.let { reminder to it }
        }
    }

    /** Still to be done: on, unanswered, and of the sort a planned or growing planting has. */
    private fun isWaiting(reminder: Reminder, planting: Planting, usual: Map<ReminderType, UsualReminder>): Boolean =
        planting.isActive &&
            ReminderSchedule.isOn(reminder, usual) &&
            !reminder.isFinished &&
            !reminder.isDismissed &&
            reminder.isReminding &&
            planting.isPlanned == (reminder.type == ReminderType.Plant) &&
            !(reminder.type == ReminderType.Harvest && planting.harvestStartedDate != null)

    /** The first due date whose notify day is after [after], or null when there is none. */
    private fun nextDue(reminder: Reminder, planting: Planting, after: LocalDate): LocalDate? {
        val first = if (reminder.type == ReminderType.Plant) planting.plantedDate else reminder.dueDate
        if (first == null) return null
        val earliest = after.plusDays(reminder.daysBefore + 1L)
        val every = reminder.everyDays
        val due = if (every == null || first >= earliest) {
            first
        } else {
            first.plusDays((first.daysUntil(earliest) + every - 1) / every * every)
        }
        return due.takeIf { it >= earliest && reminder.untilDate?.let { until -> it <= until } != false }
    }

    /** The newest due date whose notify day is after [after] and no later than [upTo]. */
    private fun latestDue(reminder: Reminder, planting: Planting, after: LocalDate, upTo: LocalDate): LocalDate? {
        val due = nextDue(reminder, planting, after) ?: return null
        val last = upTo.plusDays(reminder.daysBefore)
        if (due > last) return null
        val every = reminder.everyDays ?: return due
        val end = minOf(last, reminder.untilDate ?: last)
        return due.plusDays(due.daysUntil(end) / every * every)
    }
}
