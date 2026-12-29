package com.gardeningapp.data.scan

import kotlin.math.roundToInt

/**
 * One line of recognized text and its box in the photo's pixels, y growing downward. [angle] is the text's
 * rotation in degrees, clockwise.
 */
data class OcrLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val angle: Float = 0f,
) {
    val height: Int get() = bottom - top

    /** Which way the line reads, in clockwise quarter turns from level (0 to 3). */
    val quarterTurns: Int get() = (angle / QUARTER).roundToInt().mod(TURNS)

    /**
     * The box turned so the line reads left to right. Positions are only comparable between lines that share
     * [quarterTurns].
     */
    fun upright(): OcrLine = when (quarterTurns) {
        1 -> copy(left = top, top = -right, right = bottom, bottom = -left, angle = 0f)
        2 -> copy(left = -right, top = -bottom, right = -left, bottom = -top, angle = 0f)
        3 -> copy(left = -bottom, top = left, right = -top, bottom = right, angle = 0f)
        else -> this
    }

    private companion object {
        const val QUARTER = 90f
        const val TURNS = 4
    }
}
