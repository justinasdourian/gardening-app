package com.gardeningapp.data

import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn

/** Today where she is now. Reads the time zone on every call, since she may travel with the app open. */
fun currentDate(): LocalDate = Clock.System.todayIn(TimeZoneContext.System.currentTimeZone())

/** The local date and time where the phone is now. */
fun currentDateTime(): LocalDateTime = Clock.System.now().toLocalDateTime(TimeZoneContext.System.currentTimeZone())

fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)

fun LocalDate.plusDays(days: Long): LocalDate = plus(days, DateTimeUnit.DAY)

fun LocalDate.minusDays(days: Int): LocalDate = minus(days, DateTimeUnit.DAY)

fun LocalDate.minusDays(days: Long): LocalDate = minus(days, DateTimeUnit.DAY)

fun LocalDate.plusWeeks(weeks: Int): LocalDate = plus(weeks, DateTimeUnit.WEEK)

/** A day past the end of the resulting month becomes its last day, so January 31 plus one is in February. */
fun LocalDate.plusMonths(months: Long): LocalDate = plus(months, DateTimeUnit.MONTH)

fun YearMonth.plusMonths(months: Int): YearMonth = plus(months, DateTimeUnit.MONTH)

fun YearMonth.minusMonths(months: Int): YearMonth = minus(months, DateTimeUnit.MONTH)
