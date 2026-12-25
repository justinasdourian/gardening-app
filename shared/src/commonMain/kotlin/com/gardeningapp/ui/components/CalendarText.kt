package com.gardeningapp.ui.components

import androidx.compose.ui.text.intl.Locale
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toJavaMonth
import kotlinx.datetime.toJavaYearMonth
import kotlinx.datetime.toKotlinDayOfWeek

/** A calendar's title, such as "July 2026". */
fun YearMonth.toTitle(locale: Locale): String =
    toJavaYearMonth().format(DateTimeFormatter.ofPattern("LLLL yyyy", locale.platformLocale))

/** The weekday's short name, such as "Mon". */
fun DayOfWeek.toShortName(locale: Locale): String =
    toJavaDayOfWeek().getDisplayName(TextStyle.SHORT, locale.platformLocale)

/** The month's name standing alone, such as "July". */
fun Month.toFullName(locale: Locale): String =
    toJavaMonth().getDisplayName(TextStyle.FULL_STANDALONE, locale.platformLocale)

/** The day a week starts on where [locale] is, such as Sunday in the US. */
fun firstDayOfWeek(locale: Locale): DayOfWeek = weekStart(locale.platformLocale)

/** The day a week starts on in the phone's locale now, for code outside composition. */
fun firstDayOfWeek(): DayOfWeek = weekStart(java.util.Locale.getDefault())

private fun weekStart(locale: java.util.Locale): DayOfWeek = WeekFields.of(locale).firstDayOfWeek.toKotlinDayOfWeek()
