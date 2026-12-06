package com.gardeningapp.ui.planting

/** One square of one bed. Row and column are zero-based, like the data layer. */
data class Square(val bedId: Long, val row: Int, val column: Int)
