package com.gardeningapp.ui.components

import androidx.compose.ui.text.intl.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSLocale

actual fun YearMonth.toTitle(locale: Locale): String {
    val formatter = utcFormatter(locale.toNSLocale())
    formatter.dateFormat = "LLLL yyyy"
    return formatter.stringFromDate(LocalDate(year, month, 1).toNSDate())
}

// Apple's lists of weekdays start on Sunday.
actual fun DayOfWeek.toShortName(locale: Locale): String =
    utcFormatter(locale.toNSLocale()).shortWeekdaySymbols[isoDayNumber % DAYS_PER_WEEK] as String

actual fun Month.toFullName(locale: Locale): String =
    utcFormatter(locale.toNSLocale()).standaloneMonthSymbols[number - 1] as String

actual fun firstDayOfWeek(locale: Locale): DayOfWeek {
    val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
    calendar.locale = locale.toNSLocale()
    return weekStart(calendar)
}

actual fun firstDayOfWeek(): DayOfWeek = weekStart(NSCalendar.currentCalendar)

private const val DAYS_PER_WEEK = 7

/** Apple counts Sunday as 1, Monday as 2. */
private fun weekStart(calendar: NSCalendar): DayOfWeek {
    val daysAfterSunday = calendar.firstWeekday.toInt() - 1
    return DayOfWeek.entries[(daysAfterSunday + DAYS_PER_WEEK - 1) % DAYS_PER_WEEK]
}

private fun Locale.toNSLocale() = NSLocale(localeIdentifier = toLanguageTag())
