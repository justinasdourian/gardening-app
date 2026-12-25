package com.gardeningapp.ui.components

import android.text.format.DateFormat
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate

/** The date in the user's locale without its year unless asked, such as "May 3", or "May 3, 2027" [withYear]. */
fun LocalDate.toShortDate(withYear: Boolean): String {
    val locale = Locale.getDefault()
    val pattern = DateFormat.getBestDateTimePattern(locale, if (withYear) "yMMMd" else "MMMd")
    return toJavaLocalDate().format(DateTimeFormatter.ofPattern(pattern, locale))
}
