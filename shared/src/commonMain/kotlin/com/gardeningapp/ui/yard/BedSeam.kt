package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import com.gardeningapp.data.YardRect

/** The stretch of yard, in feet, along which two beds touch. */
internal data class BedSeam(val start: Offset, val end: Offset)

/** Where [first] and [second] share a length of edge, or null if they are apart or only meet at a corner. */
internal fun seamBetween(first: YardRect, second: YardRect): BedSeam? {
    val left = maxOf(first.left, second.left).toFloat()
    val top = maxOf(first.top, second.top).toFloat()
    val right = minOf(first.right, second.right).toFloat()
    val bottom = minOf(first.bottom, second.bottom).toFloat()
    val isVertical = left == right && top < bottom
    val isHorizontal = top == bottom && left < right
    return if (isVertical || isHorizontal) BedSeam(Offset(left, top), Offset(right, bottom)) else null
}
