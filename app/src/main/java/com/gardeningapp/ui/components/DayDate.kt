package com.gardeningapp.ui.components

import android.text.format.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The date with its weekday, such as "Mon, Jul 13", with the year too [withYear]. */
fun LocalDate.toDayDate(withYear: Boolean): String {
    val locale = Locale.getDefault()
    val pattern = DateFormat.getBestDateTimePattern(locale, if (withYear) "yEEEMMMd" else "EEEMMMd")
    return format(DateTimeFormatter.ofPattern(pattern, locale))
}
