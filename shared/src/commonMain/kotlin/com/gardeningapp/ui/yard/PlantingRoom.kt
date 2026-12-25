package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas

/** The whole of [bed] as the map draws it, so width and height swap when it is turned a quarter. */
internal fun viewBoundsOf(bed: Bed): BedArea = BedAreas.toView(BedArea.bed(bed.rowCount, bed.columnCount), bed)

/**
 * The first open place in [to] for a planting covering [area] of [from], keeping its shape on the map, in [to]'s bed
 * coordinates. Null when there is no room. [others] are [to]'s plantings.
 */
internal fun roomFor(area: BedArea, from: Bed, to: Bed, others: List<BedArea>): BedArea? {
    val shape = BedAreas.toView(area, from)
    val spot = BedAreas.firstFit(shape.width, shape.height, viewBoundsOf(to), others.map { BedAreas.toView(it, to) })
    return spot?.let { BedAreas.toBed(it, to) }
}
