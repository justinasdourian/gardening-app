package com.gardeningapp.ui.components

import java.text.NumberFormat

actual fun Int.toWholeNumber(): String = NumberFormat.getIntegerInstance().format(this)
