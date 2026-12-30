package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale
import kotlinx.datetime.LocalTime
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970

actual fun LocalTime.toTimeOfDay(is24Hour: Boolean, locale: Locale): String {
    val formatter = templateFormatter(if (is24Hour) "Hm" else "h", NSLocale(localeIdentifier = locale.toLanguageTag()))
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(toSecondOfDay().toDouble()))
}

actual fun LocalTime.toClockTime(is24Hour: Boolean, locale: Locale): String {
    val formatter = templateFormatter(if (is24Hour) "Hm" else "hm", NSLocale(localeIdentifier = locale.toLanguageTag()))
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(toSecondOfDay().toDouble()))
}

@Composable
actual fun is24HourClock(): Boolean {
    // "j" is the hour as this phone shows it, with an "a" only on a 12-hour clock.
    val pattern = NSDateFormatter.dateFormatFromTemplate("j", 0u, NSLocale.currentLocale)
    return pattern?.contains('a') != true
}
