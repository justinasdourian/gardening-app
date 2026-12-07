package com.gardeningapp.ui.planting

import com.gardeningapp.data.Planting
import java.time.LocalDate
import java.time.temporal.ChronoUnit

val Planting.square: Square get() = Square(bedId, row, column)

/** A planting dated after today is planned. See the glossary in docs/code-style.md. */
fun Planting.isPlanned(today: LocalDate): Boolean = plantedDate > today

/** Whole days from [from] to [to]. Negative when [to] is earlier. */
fun daysBetween(from: LocalDate, to: LocalDate): Int = ChronoUnit.DAYS.between(from, to).toInt()

/**
 * The clear dialog's starting removal date: today, but never before the planting date, which
 * the data layer rejects. Clearing a planned planting therefore starts at its planned date.
 */
fun defaultRemovalDate(planting: Planting, today: LocalDate): LocalDate = maxOf(today, planting.plantedDate)
