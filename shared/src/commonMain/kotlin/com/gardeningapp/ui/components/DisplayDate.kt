package com.gardeningapp.ui.components

import kotlinx.datetime.LocalDate

/** The date as users see it, in their locale, such as "Oct 20, 2026". */
expect fun LocalDate.toDisplayString(): String
