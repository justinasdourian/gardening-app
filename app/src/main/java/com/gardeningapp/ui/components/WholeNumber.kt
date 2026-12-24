package com.gardeningapp.ui.components

import java.text.NumberFormat

/** The number as users see it, in their locale, such as "5,000". */
fun Int.toWholeNumber(): String = NumberFormat.getIntegerInstance().format(this)
