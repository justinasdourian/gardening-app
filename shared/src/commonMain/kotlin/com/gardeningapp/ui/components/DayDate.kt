package com.gardeningapp.ui.components

import kotlinx.datetime.LocalDate

/** The date with its weekday, such as "Mon, Jul 13", with the year too [withYear]. */
expect fun LocalDate.toDayDate(withYear: Boolean): String
