package com.gardeningapp.ui.components

import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate

private val MediumDate: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** The date as users see it, in their locale, such as "Oct 20, 2026". */
fun LocalDate.toDisplayString(): String = toJavaLocalDate().format(MediumDate)
