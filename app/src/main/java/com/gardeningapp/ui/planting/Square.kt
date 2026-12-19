package com.gardeningapp.ui.planting

import com.gardeningapp.data.BedArea

/**
 * The one-foot spot of a bed a tap on the map means, until the bed close-up replaces it. Row and column are
 * zero-based whole feet from the bed's top-left corner.
 */
data class Square(val bedId: Long, val row: Int, val column: Int) {
    /** The whole-foot area the spot covers. */
    val area: BedArea get() = BedArea.foot(row, column)

    companion object {
        fun of(bedId: Long, foot: BedArea) =
            Square(bedId, foot.top / BedArea.UNITS_PER_FOOT, foot.left / BedArea.UNITS_PER_FOOT)
    }
}
