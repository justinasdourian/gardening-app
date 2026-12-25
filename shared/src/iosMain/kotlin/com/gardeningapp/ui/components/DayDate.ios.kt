package com.gardeningapp.ui.components

import kotlinx.datetime.LocalDate
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

actual fun LocalDate.toDayDate(withYear: Boolean): String = dayDateText(this, withYear, NSLocale.currentLocale)

internal fun dayDateText(date: LocalDate, withYear: Boolean, locale: NSLocale): String =
    templateFormatter(if (withYear) "yEEEMMMd" else "EEEMMMd", locale).stringFromDate(date.toNSDate())
