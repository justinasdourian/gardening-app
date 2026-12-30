package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale
import kotlinx.datetime.LocalTime

/** A round hour as the phone writes times, such as "10 AM", or "10:00" with [is24Hour]. */
expect fun LocalTime.toTimeOfDay(is24Hour: Boolean, locale: Locale): String

/** The time to the minute, as the phone writes it, such as "9:41 AM". */
expect fun LocalTime.toClockTime(is24Hour: Boolean, locale: Locale): String

/** Whether the phone is set to a 24-hour clock. */
@Composable
expect fun is24HourClock(): Boolean
