package com.gardeningapp.data

import kotlinx.datetime.LocalDate

/** What the gardener sets when she adds or edits a reminder. Fields the type doesn't use are ignored. */
data class ReminderDraft(
    val dueDate: LocalDate?,
    val everyDays: Int? = null,
    val untilDate: LocalDate? = null,
    /** Custom only. */
    val title: String? = null,
    /** Custom only: the date is a calendar date that doesn't move with the planted date. */
    val isFixedDate: Boolean = false,
    /** Harvest only: whether to remind her, apart from the date. */
    val isReminding: Boolean = true,
)
