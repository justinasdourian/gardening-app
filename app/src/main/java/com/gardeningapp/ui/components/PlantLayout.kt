package com.gardeningapp.ui.components

import kotlin.math.ceil
import kotlin.math.min

/** Where each plant of a planting sits in its area: an even grid, [cell] pixels a side, centered in the area. */
class PlantLayout(val cell: Float, val centers: List<PlantCenter>) {
    companion object {
        /** The most plants laid out one by one. A planting with more still fills the area, with this many marks. */
        const val MAX_LAID_OUT = 400

        /**
         * Lays out [count] plants in a [width] by [height] area, in the grid whose cells come out largest. A short
         * last row is centered.
         */
        fun of(count: Int, width: Float, height: Float): PlantLayout {
            require(count >= 1) { "A planting has at least one plant, was $count" }
            val shown = min(count, MAX_LAID_OUT)
            var best = Grid(1, shown, min(width, height / shown))
            for (columns in 1..shown) {
                val rows = ceil(shown / columns.toFloat()).toInt()
                val cell = min(width / columns, height / rows)
                if (cell > best.cell) best = Grid(columns, rows, cell)
            }
            val left = (width - best.columns * best.cell) / 2
            val top = (height - best.rows * best.cell) / 2
            val centers = List(shown) { index ->
                val row = index / best.columns
                val inRow = if (row == best.rows - 1) shown - row * best.columns else best.columns
                val rowLeft = left + (best.columns - inRow) * best.cell / 2
                PlantCenter(rowLeft + (index % best.columns + 0.5f) * best.cell, top + (row + 0.5f) * best.cell)
            }
            return PlantLayout(best.cell, centers)
        }
    }

    private class Grid(val columns: Int, val rows: Int, val cell: Float)
}

/** The middle of one plant, in pixels from the area's top-left corner. */
data class PlantCenter(val x: Float, val y: Float)
