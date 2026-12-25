package com.gardeningapp.data

/**
 * A planting's rectangle inside its bed, in whole eighths of an inch (96 to the foot). Like rows and columns before
 * it, it is in bed coordinates before rotation, so moving or turning the bed never changes it. [left] and [top] are
 * measured from the bed's top-left corner; edges shared with a neighbor don't overlap.
 */
data class BedArea(val left: Int, val top: Int, val width: Int, val height: Int) {
    init {
        require(width > 0 && height > 0) { "An area needs a positive size, was $width by $height" }
    }

    val right: Int get() = left + width
    val bottom: Int get() = top + height

    companion object {
        /** Units in one foot. */
        const val UNITS_PER_FOOT = 96

        /** The shortest side of an area: 2 inches. */
        const val MIN_SIDE = 16

        /** The whole-foot area at [row] and [column], zero-based. */
        fun foot(row: Int, column: Int) =
            BedArea(column * UNITS_PER_FOOT, row * UNITS_PER_FOOT, UNITS_PER_FOOT, UNITS_PER_FOOT)

        /** The area a whole bed of [rowCount] by [columnCount] feet covers. */
        fun bed(rowCount: Int, columnCount: Int) =
            BedArea(0, 0, columnCount * UNITS_PER_FOOT, rowCount * UNITS_PER_FOOT)
    }
}

/** A point in a bed, in the same units as [BedArea]. */
data class BedPoint(val x: Int, val y: Int)
