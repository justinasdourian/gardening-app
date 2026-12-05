package com.gardeningapp.data

import java.time.LocalDate

/** A bed as the app sees it. Squares run from row 0 to [rowCount] - 1, and likewise for columns. */
data class Bed(val id: Long, val name: String, val rowCount: Int, val columnCount: Int)

/** A crop in a square, active or historical. */
data class Planting(
    val id: Long,
    val bedId: Long,
    val row: Int,
    val column: Int,
    /** Never changes for a crop, so the UI can key per-crop styling on it. */
    val cropId: Long,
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
