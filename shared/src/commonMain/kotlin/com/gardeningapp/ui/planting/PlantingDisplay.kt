package com.gardeningapp.ui.planting

import com.gardeningapp.data.Planting
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** Whole days from [from] to [to]. Negative when [to] is earlier. */
fun daysBetween(from: LocalDate, to: LocalDate): Int = from.daysUntil(to)

/**
 * The clear dialog's starting removal date: today, but never before the planting date, which
 * the data layer rejects. Clearing a planned planting therefore starts at its planned date.
 */
fun defaultRemovalDate(planting: Planting, today: LocalDate): LocalDate = maxOf(today, planting.plantedDate)
