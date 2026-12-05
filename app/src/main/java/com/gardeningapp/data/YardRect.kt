package com.gardeningapp.data

/** A rectangle of whole yard cells: [left] and [top] are included, [right] and [bottom] are not. */
data class YardRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top

    /** True when the open interiors intersect, so rectangles that only share an edge don't overlap. */
    fun overlaps(other: YardRect): Boolean =
        left < other.right && other.left < right && top < other.bottom && other.top < bottom

    /** The rectangle grown by [feet] on every side. */
    fun inflate(feet: Int): YardRect = YardRect(left - feet, top - feet, right + feet, bottom + feet)
}
