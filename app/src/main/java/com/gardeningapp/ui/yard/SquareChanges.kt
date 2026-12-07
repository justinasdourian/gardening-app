package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.planting.isPlanned
import java.time.LocalDate

/** A crop that just went into, or came out of, a square of a bed. */
internal data class SquareChange(val bed: Bed, val square: BedSquare, val planting: Planting)

/** The yard's beds and what grows in them at one moment. */
internal data class YardSnapshot(val beds: List<Bed>, val plantings: Map<Long, Map<BedSquare, Planting>>)

/** What the map should animate: at most one crop going in and one coming out. */
internal data class SquareChanges(val planted: SquareChange? = null, val cleared: SquareChange? = null)

/**
 * What the gardener did between [before] and [after]. Only beds in both count, so the first load and a removed bed
 * animate nothing. Planned crops don't count either way: they haven't gone in the ground.
 */
internal fun changesBetween(before: YardSnapshot, after: YardSnapshot, today: LocalDate): SquareChanges {
    val beds = after.beds.filter { bed -> before.beds.any { it.id == bed.id } }

    fun onlyIn(snapshot: YardSnapshot, other: YardSnapshot): SquareChange? = beds.firstNotNullOfOrNull { bed ->
        val otherIds = other.plantings[bed.id].orEmpty().values.map { it.id }.toSet()
        snapshot.plantings[bed.id].orEmpty().entries
            .firstOrNull { (_, planting) -> planting.id !in otherIds && !planting.isPlanned(today) }
            ?.let { (square, planting) -> SquareChange(bed, square, planting) }
    }

    return SquareChanges(planted = onlyIn(after, before), cleared = onlyIn(before, after))
}
