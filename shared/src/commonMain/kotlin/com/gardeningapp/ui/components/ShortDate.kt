package com.gardeningapp.ui.components

import kotlinx.datetime.LocalDate

/** The date in the user's locale without its year unless asked, such as "May 3", or "May 3, 2027" [withYear]. */
expect fun LocalDate.toShortDate(withYear: Boolean): String
