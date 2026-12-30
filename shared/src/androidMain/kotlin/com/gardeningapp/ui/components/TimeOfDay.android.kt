package com.gardeningapp.ui.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.intl.Locale
import java.time.format.DateTimeFormatter
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toJavaLocalTime

actual fun LocalTime.toTimeOfDay(is24Hour: Boolean, locale: Locale): String {
    val pattern = DateFormat.getBestDateTimePattern(locale.platformLocale, if (is24Hour) "Hm" else "h")
    return toJavaLocalTime().format(DateTimeFormatter.ofPattern(pattern, locale.platformLocale))
}

actual fun LocalTime.toClockTime(is24Hour: Boolean, locale: Locale): String {
    val pattern = DateFormat.getBestDateTimePattern(locale.platformLocale, if (is24Hour) "Hm" else "hm")
    return toJavaLocalTime().format(DateTimeFormatter.ofPattern(pattern, locale.platformLocale))
}

@Composable
actual fun is24HourClock(): Boolean = DateFormat.is24HourFormat(LocalContext.current)
