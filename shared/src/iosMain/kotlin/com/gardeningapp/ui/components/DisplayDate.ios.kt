package com.gardeningapp.ui.components

import kotlinx.datetime.LocalDate
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

actual fun LocalDate.toDisplayString(): String = displayText(this, NSLocale.currentLocale)

internal fun displayText(date: LocalDate, locale: NSLocale): String {
    val formatter = utcFormatter(locale)
    formatter.dateStyle = NSDateFormatterMediumStyle
    return formatter.stringFromDate(date.toNSDate())
}
