package com.gardeningapp.ui.components

import androidx.compose.ui.text.intl.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth

/** A calendar's title, such as "July 2026". */
expect fun YearMonth.toTitle(locale: Locale): String

/** The weekday's short name, such as "Mon". */
expect fun DayOfWeek.toShortName(locale: Locale): String

/** The month's name standing alone, such as "July". */
expect fun Month.toFullName(locale: Locale): String

/** The day a week starts on where [locale] is, such as Sunday in the US. */
expect fun firstDayOfWeek(locale: Locale): DayOfWeek

/** The day a week starts on in the phone's locale now, for code outside composition. */
expect fun firstDayOfWeek(): DayOfWeek
