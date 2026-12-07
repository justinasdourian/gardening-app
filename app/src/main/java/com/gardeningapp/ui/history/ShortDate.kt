package com.gardeningapp.ui.history

import android.text.format.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The date in the user's locale as History rows show it, such as "May 3", or "May 3, 2027" [withYear]. */
fun LocalDate.toShortDate(withYear: Boolean): String {
    val locale = Locale.getDefault()
    val pattern = DateFormat.getBestDateTimePattern(locale, if (withYear) "yMMMd" else "MMMd")
    return format(DateTimeFormatter.ofPattern(pattern, locale))
}
