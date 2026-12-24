package com.gardeningapp.proof

import java.text.NumberFormat

actual fun formatCount(count: Int): String = NumberFormat.getIntegerInstance().format(count)
