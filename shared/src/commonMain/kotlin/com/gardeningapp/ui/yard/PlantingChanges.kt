package com.gardeningapp.ui.yard

import com.gardeningapp.data.Planting

/** What the map should animate: at most one crop going in and one coming out. */
internal data class PlantingChanges(val planted: Planting? = null, val cleared: Planting? = null)

/**
 * What the gardener did between [before] and [after], keyed by planting id. Planned crops don't count either way:
 * they haven't gone in the ground.
 */
internal fun changesBetween(before: List<Planting>, after: List<Planting>): PlantingChanges {
    val beforeIds = before.map { it.id }.toSet()
    val afterIds = after.map { it.id }.toSet()
    return PlantingChanges(
        planted = after.firstOrNull { it.id !in beforeIds && !it.isPlanned },
        cleared = before.firstOrNull { it.id !in afterIds && !it.isPlanned },
    )
}
