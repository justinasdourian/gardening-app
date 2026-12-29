package com.gardeningapp.ui.components

import kotlin.math.max
import kotlin.math.min

/**
 * How big the crop icons on a planting are drawn, in pixels, or zero for none. Every limit is passed as [dp], the
 * pixels in one dp.
 *
 * One rule for every planting: an icon takes its usual share of the room it has, is drawn up to 14 dp when that share
 * is smaller, and is never wider than the room. Under a label there is no icon once that would be under 10 dp.
 */
object PlantIconSize {
    /** Up to this many plants always have an icon each. More than that turn into dots once their cells are small. */
    const val MOST_ALWAYS_EACH = 8

    /** Under a label, the smallest icon worth drawing: a planting with no room for it shows the label alone. */
    const val SMALLEST_LABELED_DP = 10

    /** The icon small plantings and small cells are drawn up to, so far as they have the room. */
    private const val SMALLEST_DP = 14

    private const val SOWN_LARGEST_DP = 48
    private const val AMONG_DOTS_LARGEST_DP = 40
    private const val LARGEST_DP = 72

    private const val PER_CELL = 0.62f
    private const val SOWN_PER_SIDE = 0.6f

    /** The one icon of a sown planting whose body's shorter side is [shorterSide]. */
    fun sown(shorterSide: Float, hasLabel: Boolean, dp: Float): Float {
        val icon = max(min(SOWN_PER_SIDE * shorterSide, SOWN_LARGEST_DP * dp), unlabeled(shorterSide, dp))
        return fitted(icon, hasLabel, dp)
    }

    /** The one icon standing in for a plant among dots. */
    fun amongDots(shorterSide: Float, hasLabel: Boolean, dp: Float): Float {
        val icon = (PER_CELL * shorterSide).coerceIn(SMALLEST_DP * dp, AMONG_DOTS_LARGEST_DP * dp)
        return fitted(min(icon, shorterSide), hasLabel, dp)
    }

    /** Each plant's icon when all are drawn, in cells [cell] across. Never wider than its cell. */
    fun each(cell: Float, hasLabel: Boolean, dp: Float): Float {
        val icon = max(min(PER_CELL * cell, LARGEST_DP * dp), unlabeled(cell, dp))
        return fitted(icon, hasLabel, dp)
    }

    private fun fitted(icon: Float, hasLabel: Boolean, dp: Float) =
        if (hasLabel && icon < SMALLEST_LABELED_DP * dp) 0f else icon

    private fun unlabeled(side: Float, dp: Float) = min(SMALLEST_DP * dp, side)
}
