package com.gardeningapp.ui.reminders

import com.gardeningapp.data.LastTime
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderDraft
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.plusDays
import com.gardeningapp.data.plusMonths
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.yearMonth

/** Where the calendar starts looking for days to maturity when there is no date yet. */
private const val UNSET_HARVEST_DAYS = 60L
private const val DEFAULT_EVERY_DAYS = 14
private const val DEFAULT_UNTIL_MONTHS = 2L

/**
 * The add and edit sheet of one reminder. The `with…` functions return the form after one change; [draft] is what
 * gets saved.
 */
data class EditReminderForm(
    val plantingId: Long,
    val type: ReminderType,
    val plantedDate: LocalDate,
    val sowing: Sowing,
    val isPlanned: Boolean,
    val today: LocalDate,
    /** Null while adding. */
    val original: Reminder?,
    /** The original's date when the sheet opened: its current round. */
    val originalDate: LocalDate?,
    val due: LocalDate?,
    val month: YearMonth,
    val untilMonth: YearMonth,
    /** Custom only: her words. */
    val title: String = "",
    /** A new custom reminder that isn't from her list, so it needs a name. */
    val isNaming: Boolean = false,
    /** The entry in her list a new reminder comes from. */
    val savedReminderId: Long? = null,
    val isRepeating: Boolean = false,
    val everyDays: Int = DEFAULT_EVERY_DAYS,
    val isUntilDate: Boolean = false,
    val untilDate: LocalDate? = null,
    val isFixedDate: Boolean = false,
    val isReminding: Boolean = true,
    val isRepeatOpen: Boolean = false,
    /** How long she took last time, or null. */
    val lastTime: LastTime? = null,
    /** The zone the planting's suggested timing was for, such as "7b". */
    val suggestedZone: String? = null,
    /** False when opened from To do, whose row already has the button to finish it. */
    val offersFinish: Boolean = true,
    val isSaving: Boolean = false,
) {
    /** A planned crop's dates aren't known, so everything but Plant is timing after planting. */
    val isRelative: Boolean get() = isPlanned && type != ReminderType.Plant

    val days: Int? get() = due?.let { plantedDate.daysUntil(it) }

    private val isLate: Boolean get() = !isRelative && originalDate != null && originalDate <= today

    /** Whether the days after planting stepper is shown. */
    val isCounted: Boolean
        get() = type != ReminderType.Plant && !isFixedDate &&
            (isRelative || (original?.lastDoneDate == null && !isLate))

    val earliestDate: LocalDate
        get() = when {
            isRelative -> plantedDate.plusDays(1)
            type == ReminderType.Plant || !isCounted -> today
            else -> maxOf(today, plantedDate)
        }

    val choices: List<DayChoice> get() = if (isLate) dayChoices(today) else emptyList()

    /** The days it began with, when it came from the packet or her usual timing. */
    val startingDays: Int?
        get() = original?.takeIf { isCounted && it.source != ReminderSource.Her }?.startingDays

    val startingSource: ReminderSource? get() = original?.source?.takeIf { startingDays != null }

    /**
     * Whether the date still follows from [startingDays]. A suggested repeat that has only moved on to a later round
     * does, as it was never hers.
     */
    fun isAt(startingDays: Int): Boolean {
        val moved = (days ?: return false) - startingDays
        val every = original?.everyDays?.takeIf { original.source == ReminderSource.Suggested }
        return moved == 0 || (every != null && moved > 0 && moved % every == 0)
    }

    val hasCalendar: Boolean get() = !isRelative

    val canRepeat: Boolean get() = type != ReminderType.Plant && type != ReminderType.Harvest

    val canSkip: Boolean get() = !isRelative && original?.everyDays != null

    val canFinish: Boolean get() = offersFinish && !isRelative && originalDate != null

    val canDelete: Boolean get() = original != null && type != ReminderType.Harvest

    private val isUnchanged: Boolean
        get() = due == originalDate &&
            isRepeating == (original?.everyDays != null) &&
            (!isRepeating || everyDays == original?.everyDays) &&
            isReminding == original?.isReminding

    /** A late reminder left as it is has nothing to save. */
    val canSave: Boolean
        get() = !isSaving && due != null && !(isNaming && title.isBlank()) && !(isLate && isUnchanged)

    fun withDue(date: LocalDate): EditReminderForm = copy(
        due = date,
        month = date.yearMonth,
        untilDate = untilDate?.let { maxOf(it, date.plusDays(1)) },
    )

    fun withDays(days: Int): EditReminderForm = withDue(maxOf(earliestDate, plantedDate.plusDays(days)))

    fun withFewerDays(): EditReminderForm = withStep(-1)

    fun withMoreDays(): EditReminderForm = withStep(1)

    fun withMode(isFixedDate: Boolean): EditReminderForm = copy(isFixedDate = isFixedDate)

    fun withRepeating(isRepeating: Boolean): EditReminderForm = copy(isRepeating = isRepeating)

    fun withEveryDays(days: Int): EditReminderForm = copy(everyDays = days.coerceIn(ReminderRepository.EVERY_DAYS))

    fun withUntilDate(isUntilDate: Boolean): EditReminderForm {
        val date = untilDate ?: (due ?: today).plusMonths(DEFAULT_UNTIL_MONTHS)
        return copy(isUntilDate = isUntilDate, untilDate = date, untilMonth = date.yearMonth)
    }

    fun draft(): ReminderDraft = ReminderDraft(
        dueDate = due,
        everyDays = everyDays.takeIf { isRepeating && canRepeat },
        untilDate = untilDate.takeIf { isRepeating && canRepeat && isUntilDate },
        title = title.takeIf { type == ReminderType.Custom },
        isFixedDate = isFixedDate,
        isReminding = isReminding,
    )

    private fun withStep(step: Long): EditReminderForm {
        val from = due ?: plantedDate.plusDays(UNSET_HARVEST_DAYS)
        return withDue(maxOf(earliestDate, if (due == null) from else from.plusDays(step)))
    }

    companion object {
        /** The sheet for [reminder] as it stands. */
        fun editing(reminder: Reminder, planting: Planting, today: LocalDate, lastTime: LastTime?): EditReminderForm {
            val date = ReminderSchedule.dueOn(reminder, planting, today)
            return EditReminderForm(
                plantingId = planting.id,
                type = reminder.type,
                plantedDate = planting.plantedDate,
                sowing = planting.sowing,
                isPlanned = planting.isPlanned,
                today = today,
                original = reminder,
                originalDate = date,
                due = date,
                month = (date ?: maxOf(today, planting.plantedDate)).yearMonth,
                untilMonth = (reminder.untilDate ?: date ?: today).yearMonth,
                title = reminder.title.orEmpty(),
                isRepeating = reminder.everyDays != null,
                everyDays = reminder.everyDays ?: DEFAULT_EVERY_DAYS,
                isUntilDate = reminder.untilDate != null,
                untilDate = reminder.untilDate,
                isFixedDate = reminder.isFixedDate,
                isReminding = reminder.isReminding,
                lastTime = lastTime,
                suggestedZone = planting.suggestedZone,
            )
        }

        /**
         * The sheet for a new reminder, [days] after planting. One that would already be past starts from today
         * instead.
         */
        fun adding(
            type: ReminderType,
            planting: Planting,
            today: LocalDate,
            days: Int,
            everyDays: Int?,
            title: String = "",
            savedReminderId: Long? = null,
            lastTime: LastTime? = null,
        ): EditReminderForm {
            val counted = planting.plantedDate.plusDays(days)
            val due = if (planting.isPlanned) {
                planting.plantedDate.plusDays(if (days > 0) days.toLong() else DAYS_AHEAD)
            } else {
                maxOf(counted, today.plusDays(if (days > 0) 1 else DAYS_AHEAD))
            }
            return EditReminderForm(
                plantingId = planting.id,
                type = type,
                plantedDate = planting.plantedDate,
                sowing = planting.sowing,
                isPlanned = planting.isPlanned,
                today = today,
                original = null,
                originalDate = null,
                due = due,
                month = due.yearMonth,
                untilMonth = due.yearMonth,
                title = title,
                isNaming = type == ReminderType.Custom && savedReminderId == null,
                savedReminderId = savedReminderId,
                isRepeating = everyDays != null,
                everyDays = everyDays ?: DEFAULT_EVERY_DAYS,
                lastTime = lastTime,
            )
        }

        private const val DAYS_AHEAD = 7L
    }
}
