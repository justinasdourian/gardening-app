package com.gardeningapp.ui.components

import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.min

/**
 * Where each plant of a planting sits in its area: a grid of cells, [cellWidth] by [cellHeight] pixels, stretched to
 * fill the area from edge to edge.
 */
class PlantLayout(val cellWidth: Float, val cellHeight: Float, val centers: List<PlantCenter>) {
    /** The side that limits how big a plant can be drawn. */
    val cell: Float get() = min(cellWidth, cellHeight)

    /** The index of the plant nearest the middle of a [width] by [height] area, the first of equals. */
    fun middleIndex(width: Float, height: Float): Int = centers.indices.minBy {
        hypot(centers[it].x - width / 2, centers[it].y - height / 2)
    }

    /** The plants more than [distance] from [spot], whose marks leave an icon there clear. */
    fun clearOf(spot: PlantCenter, distance: Float): List<PlantCenter> =
        centers.filter { hypot(it.x - spot.x, it.y - spot.y) > distance }

    companion object {
        /** The most plants laid out one by one. A planting with more still fills the area, with this many marks. */
        const val MAX_LAID_OUT = 400

        /**
         * Lays out [count] plants in a [width] by [height] area, in the columns that make the shortest cell side
         * longest. A short last row is centered.
         */
        fun of(count: Int, width: Float, height: Float): PlantLayout {
            require(count >= 1) { "A planting has at least one plant, was $count" }
            val shown = min(count, MAX_LAID_OUT)
            var columns = 1
            var best = min(width, height / shown)
            for (candidate in 2..shown) {
                val side = min(width / candidate, height / rowsFor(shown, candidate))
                if (side > best) {
                    columns = candidate
                    best = side
                }
            }
            val rows = rowsFor(shown, columns)
            val cellWidth = width / columns
            val cellHeight = height / rows
            val centers = List(shown) { index ->
                val row = index / columns
                val inRow = if (row == rows - 1) shown - row * columns else columns
                val rowLeft = (columns - inRow) * cellWidth / 2
                PlantCenter(rowLeft + (index % columns + 0.5f) * cellWidth, (row + 0.5f) * cellHeight)
            }
            return PlantLayout(cellWidth, cellHeight, centers)
        }

        private fun rowsFor(count: Int, columns: Int) = ceil(count / columns.toFloat()).toInt()
    }
}

/** The middle of one plant, in pixels from the area's top-left corner. */
data class PlantCenter(val x: Float, val y: Float)
