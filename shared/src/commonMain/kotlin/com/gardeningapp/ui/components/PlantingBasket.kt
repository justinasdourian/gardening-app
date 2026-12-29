package com.gardeningapp.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.gardeningapp.data.Sowing
import kotlin.math.max
import kotlin.math.min

/** The thinnest room worth leaving an unlabeled planting's plants beside its basket. */
private const val SMALLEST_BESIDE_DP = 8
private const val BASKET_GAP_DP = 2

private const val DOTS_BELOW_CELL_DP = 18

/**
 * The part of [body] the plants keep so that the harvest basket at [basket] covers none of them: all of it when the
 * basket meets no plant, or else the larger of what is left beside the basket and above or below it. Null when neither
 * has room for a plant, so the basket is left off.
 */
internal fun roomBesideBasket(look: PlantingLook, body: Rect, basket: Rect, hasLabel: Boolean, dp: Float): Rect? {
    if (plantSquares(look, body, hasLabel, dp).none { it.overlaps(basket) }) return body
    val gap = BASKET_GAP_DP * dp
    val beside = body.copy(right = max(body.left, min(body.right, basket.left - gap)))
    val pastIt = if (basket.center.y < body.center.y) {
        body.copy(top = min(body.bottom, max(body.top, basket.bottom + gap)))
    } else {
        body.copy(bottom = max(body.top, min(body.bottom, basket.top - gap)))
    }
    val room = maxOf(beside, pastIt, compareBy<Rect> { it.minDimension }.thenBy { it.width * it.height })
    val smallest = if (hasLabel) PlantIconSize.SMALLEST_LABELED_DP else SMALLEST_BESIDE_DP
    return room.takeIf { it.width >= smallest * dp && it.height >= smallest * dp }
}

/** The squares the crop's icons take in [body], as [drawPlanting] lays them out. Dots and washes don't count. */
internal fun plantSquares(look: PlantingLook, body: Rect, hasLabel: Boolean, dp: Float): List<Rect> {
    if (body.width <= 0f || body.height <= 0f) return emptyList()
    if (look.sowing == Sowing.Sown) {
        val icon = PlantIconSize.sown(body.minDimension, hasLabel, dp)
        return listOfNotNull(square(body.center, icon))
    }
    if (hasLabel && body.minDimension < PlantIconSize.SMALLEST_LABELED_DP * dp) return emptyList()
    val layout = PlantLayout.of(look.plantCount, body.width, body.height)
    if (isDrawnAsDots(look, layout, dp)) {
        val middle = layout.centers[layout.middleIndex(body.width, body.height)]
        val icon = PlantIconSize.amongDots(body.minDimension, hasLabel, dp)
        return listOfNotNull(square(iconSpot(body, middle, icon), icon))
    }
    val icon = PlantIconSize.each(layout.cell, hasLabel, dp)
    return layout.centers.mapNotNull { square(body.topLeft + Offset(it.x, it.y), icon) }
}

/** Whether there are too many plants to draw each in cells this small. */
internal fun isDrawnAsDots(look: PlantingLook, layout: PlantLayout, dp: Float): Boolean =
    layout.cell < DOTS_BELOW_CELL_DP * dp && look.plantCount > PlantIconSize.MOST_ALWAYS_EACH

/** Where the icon [side] across goes for the plant at [spot]: there, nudged in where it would leave [rect]. */
internal fun iconSpot(rect: Rect, spot: PlantCenter, side: Float): Offset {
    // Not coerceIn: for an icon as wide as the area, rounding can put its low limit just past its high one.
    fun within(at: Float, from: Float, to: Float) =
        if (to - from < side) (from + to) / 2 else at.coerceAtLeast(from + side / 2).coerceAtMost(to - side / 2)
    return Offset(
        within(rect.left + spot.x, rect.left, rect.right),
        within(rect.top + spot.y, rect.top, rect.bottom),
    )
}

private fun square(center: Offset, side: Float): Rect? =
    if (side <= 0f) null else Rect(center.x - side / 2, center.y - side / 2, center.x + side / 2, center.y + side / 2)
