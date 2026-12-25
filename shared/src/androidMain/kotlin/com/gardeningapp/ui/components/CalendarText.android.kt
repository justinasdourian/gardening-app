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

actual fun YearMonth.toTitle(locale: Locale): String =
    toJavaYearMonth().format(DateTimeFormatter.ofPattern("LLLL yyyy", locale.platformLocale))

actual fun DayOfWeek.toShortName(locale: Locale): String =
    toJavaDayOfWeek().getDisplayName(TextStyle.SHORT, locale.platformLocale)

actual fun Month.toFullName(locale: Locale): String =
    toJavaMonth().getDisplayName(TextStyle.FULL_STANDALONE, locale.platformLocale)

actual fun firstDayOfWeek(locale: Locale): DayOfWeek = weekStart(locale.platformLocale)

actual fun firstDayOfWeek(): DayOfWeek = weekStart(java.util.Locale.getDefault())

private fun weekStart(locale: java.util.Locale): DayOfWeek = WeekFields.of(locale).firstDayOfWeek.toKotlinDayOfWeek()
