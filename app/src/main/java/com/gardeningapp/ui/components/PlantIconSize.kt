package com.gardeningapp.ui.components

import kotlin.math.max
import kotlin.math.min

/**
 * How big the crop icons on a planting are drawn, in pixels, or zero for none. Every limit is passed as [dp], the
 * pixels in one dp.
 */
object PlantIconSize {
    /** The smallest icon worth drawing under a label, and the one a planting too narrow for a label shows. */
    private const val SMALLEST_DP = 14

    private const val SOWN_SMALLEST_DP = 16
    private const val SOWN_LARGEST_DP = 48
    private const val AMONG_DOTS_LARGEST_DP = 40
    private const val LARGEST_DP = 72

    private const val PER_CELL = 0.62f
    private const val SOWN_PER_SIDE = 0.6f

    /** The one icon of a sown planting whose body's shorter side is [shorterSide]. */
    fun sown(shorterSide: Float, hasLabel: Boolean, dp: Float): Float {
        val icon = min(SOWN_PER_SIDE * shorterSide, SOWN_LARGEST_DP * dp)
        if (icon >= SOWN_SMALLEST_DP * dp) return icon
        return if (hasLabel) 0f else unlabeled(shorterSide, dp)
    }

    /** The one icon standing in for a plant among dots. */
    fun amongDots(shorterSide: Float, hasLabel: Boolean, dp: Float): Float {
        val icon = (PER_CELL * shorterSide).coerceIn(SMALLEST_DP * dp, AMONG_DOTS_LARGEST_DP * dp)
        return if (hasLabel) icon else min(icon, shorterSide)
    }

    /** Each plant's icon when all are drawn, in cells [cell] across. */
    fun each(cell: Float, shorterSide: Float, hasLabel: Boolean, dp: Float): Float {
        val icon = min(PER_CELL * cell, LARGEST_DP * dp)
        if (icon >= SMALLEST_DP * dp) return icon
        return if (hasLabel) 0f else max(icon, unlabeled(shorterSide, dp))
    }

    private fun unlabeled(shorterSide: Float, dp: Float) = min(SMALLEST_DP * dp, shorterSide)
}
