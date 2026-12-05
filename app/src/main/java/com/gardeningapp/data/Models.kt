package com.gardeningapp.data

import java.time.LocalDate

/** A bed as the app sees it. Rows run 0 until [rows], columns 0 until [columns]. */
data class Bed(
    val id: Long,
    val name: String,
    val columns: Int,
    val rows: Int,
)

/** A crop in a square, active or historical. */
data class Planting(
    val id: Long,
    val bedId: Long,
    val row: Int,
    val column: Int,
    val cropName: String,
    val variety: String?,
    val plantCount: Int,
    val plantedDate: LocalDate,
    /** Null while the crop is in the ground. */
    val removedDate: LocalDate?,
) {
    val isActive: Boolean get() = removedDate == null
}

/** Thrown when planting into a square that already has an active planting. */
class SquareOccupiedException(val bedId: Long, val row: Int, val column: Int) :
    IllegalStateException("Square ($row, $column) in bed $bedId already has an active planting")
