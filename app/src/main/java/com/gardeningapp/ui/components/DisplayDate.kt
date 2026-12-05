package com.gardeningapp.ui.components

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val MediumDate: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** The date as users see it, in their locale, such as "Oct 20, 2026". */
fun LocalDate.toDisplayString(): String = format(MediumDate)
