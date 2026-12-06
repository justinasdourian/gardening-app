package com.gardeningapp.ui.yard

import androidx.annotation.StringRes

/** A short note shown briefly at the bottom of the screen. [argument] fills the string's `%1$s`, if it has one. */
data class YardMessage(@StringRes val textRes: Int, val argument: String? = null)
