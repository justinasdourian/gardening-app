package com.gardeningapp.ui.components

import android.text.format.DateFormat
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate

actual fun LocalDate.toShortDate(withYear: Boolean): String {
    val locale = Locale.getDefault()
    val pattern = DateFormat.getBestDateTimePattern(locale, if (withYear) "yMMMd" else "MMMd")
    return toJavaLocalDate().format(DateTimeFormatter.ofPattern(pattern, locale))
}
