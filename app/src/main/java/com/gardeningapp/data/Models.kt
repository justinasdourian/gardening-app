package com.gardeningapp.data

import java.time.LocalDate

/**
 * An active bed as the app sees it. Squares run from row 0 to [rowCount] - 1, and likewise for columns;
 * they keep those numbers wherever the bed sits or however it is turned.
 */
data class Bed(val id: Long, val name: String, val rowCount: Int, val columnCount: Int, val placement: BedPlacement) {
    /** The yard cells the bed covers, which depends on its rotation. */
    val footprint: YardRect get() = YardGeometry.footprint(rowCount, columnCount, placement)
}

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
    /** The gardener's notes, at most [GardenRepository.MAX_NOTES_LENGTH] characters, or null when there are none. */
    val notes: String?,
    /** A planned planting that was canceled before it went in. Always false for an active planting. */
    val isCanceled: Boolean,
) {
    val isActive: Boolean get() = removedDate == null
}

/** One planting as History lists it, with the bed's name as it was when the crop was cleared (current while growing). */
data class HistoryEntry(val planting: Planting, val bedName: String)

/** Thrown when planting into a square that already has an active planting. */
class SquareOccupiedException(val bedId: Long, val row: Int, val column: Int) :
    IllegalStateException("Square ($row, $column) in bed $bedId already has an active planting")

/** Thrown when adding a bed to a yard that already has [limit] active beds. */
class BedLimitException(val limit: Int) : IllegalStateException("A yard holds at most $limit beds")

/** Thrown when an active bed already has [name], ignoring case. Archived beds keep their names free. */
class BedNameTakenException(val name: String) : IllegalStateException("Another bed is already named $name")

/** Thrown when a bed would sit on top of another active bed. Beds that share an edge don't overlap. */
class BedOverlapException : IllegalStateException("Bed would overlap another bed")

/** Thrown when removing a bed that still has active or planned plantings, in [squares]. */
class BedNotEmptyException(val squares: List<BedSquare>) :
    IllegalStateException("Bed still has crops in ${squares.size} squares")

/** What removing a bed did to it. */
enum class BedRemoval {
    /** The bed never had a planting, so its row is gone. */
    Deleted,

    /** The bed has planting history, so it left the map but stays in the database. */
    Archived,
}
