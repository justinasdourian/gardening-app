package com.gardeningapp.data.scan

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

/** A point as Apple's reader gives it: 0 to 1 across the turned photo, from its bottom left. */
data class UnitPoint(val x: Double, val y: Double)

/** A line's corners as Apple's reader gives them, named as the text reads. */
data class UnitQuad(
    val topLeft: UnitPoint,
    val topRight: UnitPoint,
    val bottomRight: UnitPoint,
    val bottomLeft: UnitPoint,
)

/**
 * A line Apple's reader found, as an [OcrLine] in the pixels of the photo turned [degrees] clockwise, from its
 * top left. [photoWidth] and [photoHeight] are the photo's size before the turn.
 */
fun visionLine(text: String, corners: UnitQuad, photoWidth: Int, photoHeight: Int, degrees: Int): OcrLine {
    val isSideways = degrees % 180 != 0
    val width = if (isSideways) photoHeight else photoWidth
    val height = if (isSideways) photoWidth else photoHeight
    val (xs, ys) = with(corners) { listOf(topLeft, topRight, bottomRight, bottomLeft) }
        .map { (it.x * width) to ((1 - it.y) * height) }
        .unzip()
    val across = (corners.topRight.x - corners.topLeft.x) * width
    val down = (corners.topLeft.y - corners.topRight.y) * height
    return OcrLine(
        text = text,
        left = xs.min().roundToInt(),
        top = ys.min().roundToInt(),
        right = xs.max().roundToInt(),
        bottom = ys.max().roundToInt(),
        angle = (atan2(down, across) * 180 / PI).toFloat(),
    )
}
