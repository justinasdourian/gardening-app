package com.gardeningapp.ui.components

import kotlinx.datetime.LocalDate
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

actual fun LocalDate.toShortDate(withYear: Boolean): String = shortDateText(this, withYear, NSLocale.currentLocale)

internal fun shortDateText(date: LocalDate, withYear: Boolean, locale: NSLocale): String =
    templateFormatter(if (withYear) "yMMMd" else "MMMd", locale).stringFromDate(date.toNSDate())
