package com.gardeningapp.ui.components

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.ui.text.intl.Locale
import java.time.format.DateTimeFormatter
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toJavaLocalTime

/** A round hour as the phone writes times, such as "10 AM" or "10:00" on a 24-hour clock. */
fun LocalTime.toTimeOfDay(context: Context, locale: Locale): String {
    val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "h"
    val pattern = DateFormat.getBestDateTimePattern(locale.platformLocale, skeleton)
    return toJavaLocalTime().format(DateTimeFormatter.ofPattern(pattern, locale.platformLocale))
}
