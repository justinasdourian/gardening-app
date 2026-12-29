package com.gardeningapp.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * The reminder rules. Nothing runs at midnight: rounds and the To do list are worked out from the stored date and today
 * on each read. See docs/decisions/reminders.md.
 */
object ReminderSchedule {
    /** How long an unanswered Thin, Fertilize or custom reminder stays in To do. */
    const val LEAVES_AFTER_DAYS = 7L

    /** The day [reminder] falls due as of [today], a repeat's current round, or null when it has no date yet. */
    fun dueOn(reminder: Reminder, planting: Planting, today: LocalDate): LocalDate? {
        if (reminder.type == ReminderType.Plant) return planting.plantedDate
        val due = reminder.dueDate ?: return null
        val every = reminder.everyDays
        if (every == null || reminder.isFinished) return due
        val latest = minOf(today, reminder.untilDate ?: today)
        if (latest <= due) return due
        return due.plusDays(due.daysUntil(latest) / every * every)
    }

    /** Plant and custom reminders can't be switched off for the garden. One she added herself stays on. */
    fun isOn(reminder: Reminder, usual: Map<ReminderType, UsualReminder>): Boolean =
        reminder.type == ReminderType.Plant ||
            reminder.type == ReminderType.Custom ||
            reminder.isKept ||
            (usual[reminder.type] ?: UsualReminder.default(reminder.type)).isOn

    /** Whether To do shows [reminder]. A planned crop only has Plant; Plant and Harvest wait for an answer. */
    fun isListed(
        reminder: Reminder,
        planting: Planting,
        usual: Map<ReminderType, UsualReminder>,
        today: LocalDate,
    ): Boolean {
        if (!planting.isActive || !isOn(reminder, usual)) return false
        if (reminder.isFinished || reminder.isDismissed || !reminder.isReminding) return false
        if (planting.isPlanned != (reminder.type == ReminderType.Plant)) return false
        if (reminder.type == ReminderType.Harvest && planting.harvestStartedDate != null) return false
        val due = dueOn(reminder, planting, today) ?: return false
        // A later planted date can push a repeat past its last day.
        if (reminder.untilDate?.let { due > it } == true) return false
        return reminder.type == ReminderType.Plant ||
            reminder.type == ReminderType.Harvest ||
            due >= today.minusDays(LEAVES_AFTER_DAYS)
    }

    /** Whether To do asks her to add a harvest date for this growing planting. */
    fun needsHarvestDate(reminder: Reminder, planting: Planting, usual: Map<ReminderType, UsualReminder>): Boolean =
        reminder.type == ReminderType.Harvest &&
            reminder.dueDate == null &&
            reminder.isReminding &&
            planting.isActive &&
            !planting.isPlanned &&
            planting.harvestStartedDate == null &&
            isOn(reminder, usual)

    /** The built-in types a planting gets. Rows are made whether or not the type is on; off ones are hidden. */
    fun typesFor(isPlanned: Boolean, sowing: Sowing): List<ReminderType> = listOfNotNull(
        ReminderType.Plant.takeIf { isPlanned },
        ReminderType.Harvest,
        ReminderType.Thin.takeIf { sowing == Sowing.Sown },
        ReminderType.Fertilize,
    )

    /** A new built-in reminder. [packetDays] is the packet's earliest days to maturity, used by Harvest. */
    fun create(plantingId: Long, plantedDate: LocalDate, usual: UsualReminder, packetDays: Int?): Reminder {
        val blank = Reminder(plantingId = plantingId, type = usual.type)
        return when (usual.type) {
            ReminderType.Plant -> blank.copy(daysBefore = usual.days)

            ReminderType.Harvest -> blank.copy(
                dueDate = packetDays?.let { plantedDate.plusDays(it) },
                startingDays = packetDays,
                source = if (packetDays == null) ReminderSource.Usual else ReminderSource.Packet,
                daysBefore = usual.days,
            )

            else -> blank.copy(
                dueDate = plantedDate.plusDays(usual.days),
                startingDays = usual.days,
                everyDays = usual.everyDays,
            )
        }
    }

    /** Thin, Fertilize or a custom reminder marked done on [day]. A repeat counts its next round from that day. */
    fun markedDone(reminder: Reminder, day: LocalDate, today: LocalDate): Reminder = countedFrom(
        reminder.copy(firstDoneDate = reminder.firstDoneDate ?: day, lastDoneDate = day, isDismissed = false),
        day,
        today,
    )

    /** The day it was last done, corrected to [day]. */
    fun doneDayChanged(reminder: Reminder, day: LocalDate, today: LocalDate): Reminder {
        val first = reminder.firstDoneDate
        val isOnlyTime = first == reminder.lastDoneDate
        val newFirst = if (first == null || isOnlyTime || day < first) day else first
        return countedFrom(reminder.copy(firstDoneDate = newFirst, lastDoneDate = day), day, today)
    }

    /** Takes back the last time it was done, for a finished reminder. */
    fun markedNotDone(reminder: Reminder): Reminder {
        val first = reminder.firstDoneDate.takeIf { it != reminder.lastDoneDate }
        return reminder.copy(firstDoneDate = first, lastDoneDate = first, isFinished = false, isDismissed = false)
    }

    /** Skips the current round of a repeat. Past its last day, or without a repeat, it just leaves To do. */
    fun movedToNextRound(reminder: Reminder, planting: Planting, today: LocalDate): Reminder {
        val every = reminder.everyDays ?: return reminder.copy(isDismissed = true)
        val next = checkNotNull(dueOn(reminder, planting, today)) { "A repeat has a date" }.plusDays(every)
        val isOver = reminder.untilDate?.let { next > it } ?: false
        return if (isOver) reminder.copy(isDismissed = true) else reminder.copy(dueDate = next)
    }

    /** The planted date moved by [days]. Fixed dates and repeats already done once stay put. */
    fun shifted(reminder: Reminder, days: Int): Reminder {
        // Plant has no date of its own, but a plan that moved asks again.
        if (days != 0 && reminder.type == ReminderType.Plant) return reminder.copy(isDismissed = false)
        val due = reminder.dueDate
        // A finished one-off moves too, so Mark not done brings it back on the right day.
        val isFinishedOneOff = reminder.isFinished && reminder.everyDays == null
        if (days == 0 || due == null || reminder.isFixedDate ||
            (reminder.firstDoneDate != null && !isFinishedOneOff)
        ) {
            return reminder
        }
        return reminder.copy(dueDate = due.plusDays(days), isDismissed = false)
    }

    /**
     * Harvest after the packet or its days to maturity changed. A date she set herself stays, and so does an untouched
     * suggestion when there are no packet days to replace it.
     */
    fun withPacketDays(reminder: Reminder, plantedDate: LocalDate, packetDays: Int?): Reminder {
        require(reminder.type == ReminderType.Harvest) { "Only Harvest follows the packet" }
        if (hasOwnDate(reminder, plantedDate)) return withPacketStart(reminder, plantedDate, packetDays)
        if (reminder.source == ReminderSource.Suggested && reminder.dueDate != null && packetDays == null) {
            return reminder
        }
        val due = packetDays?.let { plantedDate.plusDays(it) }
        return reminder.copy(
            dueDate = due,
            startingDays = packetDays,
            source = if (packetDays == null) ReminderSource.Usual else ReminderSource.Packet,
            isDismissed = reminder.isDismissed && due == reminder.dueDate,
        )
    }

    private fun hasOwnDate(reminder: Reminder, plantedDate: LocalDate): Boolean {
        val due = reminder.dueDate ?: return false
        val days = reminder.startingDays
        val isCounted = reminder.source == ReminderSource.Packet || reminder.source == ReminderSource.Suggested
        return !isCounted || days == null || due != plantedDate.plusDays(days)
    }

    /**
     * A repeat moved on to its first round on or after [today], for a type that was just switched back on. With no
     * such round left before its last day, it just leaves To do.
     */
    fun rolledForward(reminder: Reminder, today: LocalDate): Reminder {
        val every = reminder.everyDays ?: return reminder
        val due = reminder.dueDate ?: return reminder
        if (reminder.isFinished || due >= today) return reminder
        val next = firstRound(due, every, today)
        val isOver = reminder.untilDate?.let { next > it } ?: false
        return if (isOver) reminder.copy(isDismissed = true) else reminder.copy(dueDate = next)
    }

    /** Her own harvest date stays, but "Use packet timing" must offer the new packet's days, if it has any. */
    private fun withPacketStart(reminder: Reminder, plantedDate: LocalDate, packetDays: Int?): Reminder {
        if (packetDays != null) return reminder.copy(startingDays = packetDays, source = ReminderSource.Packet)
        val own = reminder.dueDate?.let { plantedDate.daysUntil(it) }
        return reminder.copy(startingDays = own, source = ReminderSource.Her)
    }

    private fun countedFrom(reminder: Reminder, day: LocalDate, today: LocalDate): Reminder {
        val every = reminder.everyDays ?: return reminder.copy(isFinished = true)
        val next = firstRound(day.plusDays(every), every, today)
        val isOver = reminder.untilDate?.let { next > it } ?: false
        return if (isOver) reminder.copy(isFinished = true) else reminder.copy(dueDate = next, isFinished = false)
    }

    /** The first of [from], [from] + [every] days, and so on, that isn't before [today]. */
    private fun firstRound(from: LocalDate, every: Int, today: LocalDate): LocalDate {
        if (from >= today) return from
        val rounds = (from.daysUntil(today) + every - 1) / every
        return from.plusDays(rounds * every)
    }
}
