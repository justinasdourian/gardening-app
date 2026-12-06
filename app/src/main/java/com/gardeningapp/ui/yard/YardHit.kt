package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardGeometry
import kotlin.math.floor

/** A square of [bed] under a touch. */
data class YardHit(val bed: Bed, val square: BedSquare)

/**
 * The square under [point], given in yard feet, or null for empty yard. Uses the same geometry as drawing,
 * so a tap always lands on the square it was drawn on, whatever the bed's rotation.
 */
fun findHit(beds: List<Bed>, point: Offset): YardHit? {
    val cell = YardCell(floor(point.x).toInt(), floor(point.y).toInt())
    return beds.asReversed().firstNotNullOfOrNull { bed ->
        YardGeometry.yardCellToSquare(bed.rowCount, bed.columnCount, bed.placement, cell)?.let { YardHit(bed, it) }
    }
}
