package com.gardeningapp.ui.planting

import com.gardeningapp.data.Planting
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

val Planting.square: Square get() = Square(bedId, row, column)

/** A planting dated after today is planned. See the glossary in docs/code-style.md. */
fun Planting.isPlanned(today: LocalDate): Boolean = plantedDate > today

/** The letter shown on a planted square: the crop name's first character, uppercased. */
fun cropInitial(cropName: String): String = cropName.trim().take(1).uppercase(Locale.getDefault())

/** Whole days from [from] to [to]. Negative when [to] is earlier. */
fun daysBetween(from: LocalDate, to: LocalDate): Int = ChronoUnit.DAYS.between(from, to).toInt()

/**
 * The clear dialog's starting removal date: today, but never before the planting date, which
 * the data layer rejects. Clearing a planned planting therefore starts at its planned date.
 */
fun defaultRemovalDate(planting: Planting, today: LocalDate): LocalDate = maxOf(today, planting.plantedDate)
