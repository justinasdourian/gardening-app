package com.gardeningapp.ui.components

import androidx.compose.ui.geometry.Offset
import kotlin.math.min

/**
 * Where a bed's seed dots sit: one per half-inch cell of the bed's ground, in bed units before turning, placed in the
 * cell's middle 70% by a hash of the bed and cell. They belong to the ground, so resizing a planting only uncovers or
 * hides them.
 */
object SeedDots {
    /** Half an inch, in bed units. */
    const val CELL_UNITS = 4

    private const val INNER = 0.7f
    private const val MARGIN = (1f - INNER) / 2

    /** The dot of the cell at [cellX], [cellY] of bed [bedId], in bed units. */
    fun position(bedId: Long, cellX: Int, cellY: Int): Offset = Offset(
        (cellX + MARGIN + INNER * unit(bedId, cellX, cellY, salt = 1)) * CELL_UNITS,
        (cellY + MARGIN + INNER * unit(bedId, cellX, cellY, salt = 2)) * CELL_UNITS,
    )

    /**
     * The share of cells that keep their dot when a cell is [cellPx] pixels and dots stop crowding at [fullPx]: all of
     * them from there up, and fewer with the square of the zoom below it.
     */
    fun share(cellPx: Float, fullPx: Float): Float = min(1f, (cellPx / fullPx) * (cellPx / fullPx))

    /** Whether this cell is among the [share] that keep their dot. */
    fun isKept(bedId: Long, cellX: Int, cellY: Int, share: Float): Boolean =
        share >= 1f || unit(bedId, cellX, cellY, salt = 3) < share

    /** A repeatable pseudo-random number from 0 up to 1. */
    private fun unit(bedId: Long, cellX: Int, cellY: Int, salt: Int): Float {
        var x = bedId * 0x9E3779B1L + cellX * 0x85EBCA6BL + cellY * 0x27D4EB2FL + salt * 0xC2B2AE35L
        x = x xor (x ushr 15)
        x *= 0x2C1B3C6DL
        x = x xor (x ushr 12)
        x *= 0x297A2D39L
        x = x xor (x ushr 15)
        return (x and 0xFFFF) / 65536f
    }
}
