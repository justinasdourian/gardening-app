package com.gardeningapp.data

import kotlin.math.abs

/**
 * All yard coordinate math, in whole feet, with no floating point. See docs/shipped/multi-bed/tech-spec.md.
 * A bed is [columnCount] wide and [rowCount] tall before turning; odd quarter turns swap the two.
 */
object YardGeometry {
    /** Beds stay within this many feet of the origin, far from Int overflow. */
    const val MAX_COORDINATE = 1000

    /** Free space [findOpenPlacement] leaves around a new bed so name tags don't collide. */
    private const val PLACEMENT_GAP = 1

    fun footprint(rowCount: Int, columnCount: Int, placement: BedPlacement): YardRect {
        val isSideways = placement.quarterTurns % 2 == 1
        val width = if (isSideways) rowCount else columnCount
        val height = if (isSideways) columnCount else rowCount
        return YardRect(placement.yardX, placement.yardY, placement.yardX + width, placement.yardY + height)
    }

    /** The yard cell where the square at [row], [column] is drawn. */
    fun squareToYardCell(rowCount: Int, columnCount: Int, placement: BedPlacement, row: Int, column: Int): YardCell =
        with(placement) {
            when (quarterTurns) {
                0 -> YardCell(yardX + column, yardY + row)
                1 -> YardCell(yardX + rowCount - 1 - row, yardY + column)
                2 -> YardCell(yardX + columnCount - 1 - column, yardY + rowCount - 1 - row)
                3 -> YardCell(yardX + row, yardY + columnCount - 1 - column)
                else -> error("quarterTurns must be 0 to 3, was $quarterTurns")
            }
        }

    /** The inverse of [squareToYardCell]: the square drawn at [cell], or null outside the bed. */
    fun yardCellToSquare(rowCount: Int, columnCount: Int, placement: BedPlacement, cell: YardCell): BedSquare? {
        val dx = cell.x - placement.yardX
        val dy = cell.y - placement.yardY
        val square = when (placement.quarterTurns) {
            0 -> BedSquare(row = dy, column = dx)
            1 -> BedSquare(row = rowCount - 1 - dx, column = dy)
            2 -> BedSquare(row = rowCount - 1 - dy, column = columnCount - 1 - dx)
            3 -> BedSquare(row = dx, column = columnCount - 1 - dy)
            else -> error("quarterTurns must be 0 to 3, was ${placement.quarterTurns}")
        }
        return square.takeIf { it.row in 0 until rowCount && it.column in 0 until columnCount }
    }

    /**
     * Turns a bed 90° clockwise about its center, then snaps to the grid. Division truncates, so two
     * turns of a bed whose sides differ by an odd number return to the start and never drift.
     */
    fun rotateClockwise(rowCount: Int, columnCount: Int, placement: BedPlacement): BedPlacement {
        val before = footprint(rowCount, columnCount, placement)
        return BedPlacement(
            yardX = placement.yardX + (before.width - before.height) / 2,
            yardY = placement.yardY + (before.height - before.width) / 2,
            quarterTurns = (placement.quarterTurns + 1) % QUARTER_TURNS,
        )
    }

    /**
     * The first spot, searching rings outward from [near], where a [width] by [height] bed centered on
     * [near] fits with a one-foot gap from every rectangle in [occupied]. Rings scan in a fixed order,
     * so the result is deterministic. The grid has no edge, so a gapped spot always exists.
     */
    fun findOpenPlacement(width: Int, height: Int, near: YardCell, occupied: List<YardRect>): BedPlacement {
        val centeredX = near.x - width / 2
        val centeredY = near.y - height / 2
        val gapped = occupied.map { it.inflate(PLACEMENT_GAP) }
        return generateSequence(0) { it + 1 }
            .flatMap { radius -> ringOffsets(radius) }
            .map { (dx, dy) ->
                YardRect(centeredX + dx, centeredY + dy, centeredX + dx + width, centeredY + dy + height)
            }
            .first { candidate -> gapped.none { it.overlaps(candidate) } }
            .let { BedPlacement(it.left, it.top) }
    }

    /** Offsets at Chebyshev distance [radius] from the origin, row by row from the top. */
    private fun ringOffsets(radius: Int): Sequence<Pair<Int, Int>> = sequence {
        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                if (maxOf(abs(dx), abs(dy)) == radius) yield(dx to dy)
            }
        }
    }

    private const val QUARTER_TURNS = 4
}
