package com.gardeningapp.ui.todo

import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import kotlinx.datetime.LocalDate

/**
 * One reminder of one planting on one day. [isLater] marks a round of a repeat after the current one, which can be
 * seen in the calendar but not acted on.
 */
data class TodoEntry(
    val reminder: Reminder,
    val planting: Planting,
    val bedName: String,
    val date: LocalDate,
    val isLater: Boolean = false,
    val gardenId: Long = 0,
    /** Set when her gardens are mixed, so each line says which one it is in. */
    val gardenName: String? = null,
)
