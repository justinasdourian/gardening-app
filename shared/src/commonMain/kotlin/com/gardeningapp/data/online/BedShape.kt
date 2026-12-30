package com.gardeningapp.data.online

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.data.entity.BedEntity

/**
 * Converts between the phone's bed, in whole feet and quarter turns, and the saved one, which could also be turned
 * to any angle or be round. A saved bed the phone can't hold exactly counts as a newer format.
 */
internal object BedShape {
    private const val RECTANGLE = "Rectangle"
    private const val QUARTER = 90
    private const val FOOT = BedArea.UNITS_PER_FOOT

    fun contents(bed: BedEntity): BedContents {
        val placement = BedPlacement(bed.yardX, bed.yardY, bed.quarterTurns)
        val footprint = YardGeometry.footprint(bed.rowCount, bed.columnCount, placement)
        return BedContents(
            name = bed.name,
            shape = RECTANGLE,
            width = bed.columnCount * FOOT,
            length = bed.rowCount * FOOT,
            centerX = (footprint.left + footprint.right) * FOOT / 2,
            centerY = (footprint.top + footprint.bottom) * FOOT / 2,
            angle = bed.quarterTurns * QUARTER,
            archivedDate = bed.archivedDate,
        )
    }

    /** [bed] at [placement], with the same size. */
    fun moved(bed: BedContents, placement: BedPlacement): BedContents {
        val footprint = YardGeometry.footprint(rowCount(bed), columnCount(bed), placement)
        return bed.copy(
            centerX = (footprint.left + footprint.right) * FOOT / 2,
            centerY = (footprint.top + footprint.bottom) * FOOT / 2,
            angle = placement.quarterTurns * QUARTER,
        )
    }

    /** @throws NewerFormatException when the phone can't hold [bed] exactly. */
    fun require(bed: BedContents) {
        placement(bed)
    }

    fun rowCount(bed: BedContents): Int = bed.length / FOOT

    fun columnCount(bed: BedContents): Int = bed.width / FOOT

    /** @throws NewerFormatException when the phone can't hold [bed] exactly. */
    fun placement(bed: BedContents): BedPlacement {
        val sizes = listOf(bed.width, bed.length)
        val isSize = sizes.all { it % FOOT == 0 && it / FOOT in BedEntity.SIZE_RANGE }
        if (bed.shape != RECTANGLE || !isSize || bed.angle !in 0..3 * QUARTER || bed.angle % QUARTER != 0) {
            throw NewerFormatException()
        }
        val turns = bed.angle / QUARTER
        val across = if (turns % 2 == 1) bed.length else bed.width
        val down = if (turns % 2 == 1) bed.width else bed.length
        return BedPlacement(corner(bed.centerX, across), corner(bed.centerY, down), turns)
    }

    private fun corner(center: Int, side: Int): Int {
        val corner = center - side / 2
        val feet = corner / FOOT
        if (corner % FOOT != 0 || feet !in -YardGeometry.MAX_COORDINATE..YardGeometry.MAX_COORDINATE) {
            throw NewerFormatException()
        }
        return feet
    }
}
