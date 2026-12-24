package com.gardeningapp.data

import kotlinx.datetime.LocalDate

/**
 * The timing of one reminder on a planting, and what the gardener did about it. Whether the crop is planned or being
 * harvested lives on the [Planting].
 */
data class Reminder(
    val id: Long = 0,
    val plantingId: Long,
    val type: ReminderType,
    /** Custom reminders only, at most [ReminderRepository.MAX_TITLE_LENGTH] code points. */
    val title: String? = null,
    /** The entry in her own list that a custom reminder came from, or null. */
    val savedReminderId: Long? = null,
    /**
     * The next date, or null when there is none yet. Always null for [ReminderType.Plant], which uses the planted date.
     * A repeat's current round may be later than this: see [ReminderSchedule.dueOn].
     */
    val dueDate: LocalDate? = null,
    /** A calendar date she picked for a custom reminder, which doesn't move with the planted date. */
    val isFixedDate: Boolean = false,
    /** Repeat interval in days, or null for a one-time reminder. */
    val everyDays: Int? = null,
    /** The last day a repeat may fall on, or null to run until the crop is cleared. */
    val untilDate: LocalDate? = null,
    /** The days after planting it began with, or null when it began without a date. */
    val startingDays: Int? = null,
    val source: ReminderSource = ReminderSource.Usual,
    /** How many days ahead to notify. Plant and Harvest only. */
    val daysBefore: Int = 0,
    val firstDoneDate: LocalDate? = null,
    val lastDoneDate: LocalDate? = null,
    val isFinished: Boolean = false,
    /** Clear reminders took it out of To do. A new date resets it. */
    val isDismissed: Boolean = false,
    /** Harvest only: false after she deletes it, which keeps the date. */
    val isReminding: Boolean = true,
    /** She added it to this planting herself, so it stays on while its type is off. */
    val isKept: Boolean = false,
)
