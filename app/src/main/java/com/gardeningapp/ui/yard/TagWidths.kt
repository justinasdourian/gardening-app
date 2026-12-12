package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import kotlin.math.abs

/**
 * How wide each bed's name tag may be, in pixels by bed id. A tag starts at its bed's left edge and grows right to
 * fit the whole name ([nameWidth] plus [TagSizes.chrome]), up to [TagSizes.maxWidth], and never below the bed's own
 * width. It stops [TagSizes.neighborGap] short of the next tag to its right whose strip overlaps its own, so
 * neighbors never overlap. The selected bed ignores its neighbors and gets all the room it wants: it is drawn on
 * top and the others fit around it. Only zoom and the beds' places matter, never the pan.
 */
internal fun tagWidths(
    beds: List<Bed>,
    zoom: Float,
    selectedBedId: Long?,
    sizes: TagSizes,
    nameWidth: (Bed) -> Float,
): Map<Long, Float> = beds.associate { bed ->
    val wanted = minOf(nameWidth(bed) + sizes.chrome, sizes.maxWidth)
    val room = if (bed.id == selectedBedId) Float.MAX_VALUE else roomToNeighbor(bed, beds, zoom, sizes)
    bed.id to maxOf(bed.footprint.width * zoom, minOf(wanted, room))
}

private fun roomToNeighbor(bed: Bed, beds: List<Bed>, zoom: Float, sizes: TagSizes): Float {
    val left = bed.footprint.left
    val top = bed.footprint.top
    return beds.minOfOrNull { other ->
        val isRightOfBed = other.footprint.left > left
        // Every tag is one strip tall, so strips overlap vertically when their tops are closer than that.
        val sharesStrip = abs(other.footprint.top - top) * zoom < sizes.reach
        if (isRightOfBed && sharesStrip) (other.footprint.left - left) * zoom - sizes.neighborGap else Float.MAX_VALUE
    } ?: Float.MAX_VALUE
}
