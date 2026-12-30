package com.gardeningapp.ui.gardens

import com.gardeningapp.data.Bed
import com.gardeningapp.data.Garden
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** One of her gardens with what is on its map. [hasHistory] is true once anything there has gone in the ground. */
data class GardenSummary(
    val garden: Garden,
    val beds: List<Bed>,
    val plantings: List<Planting>,
    val hasHistory: Boolean = false,
) {
    val plantedCount: Int get() = plantings.count { !it.isPlanned }
    val plannedCount: Int get() = plantings.count { it.isPlanned }
}

/** Her gardens, oldest first, each with its beds and what is growing or planned in them, updated live. */
fun GardenRepository.observeGardenSummaries(): Flow<List<GardenSummary>> =
    combine(gardens.all, observeAllBeds(), observeAllPlantings(), observeHistory()) { list, beds, plantings, history ->
        val bedsByGarden = beds.groupBy { it.gardenId }
        val byBed = plantings.groupBy { it.bedId }
        val grown = history.mapTo(mutableSetOf()) { it.gardenId }
        list.map { garden ->
            val inGarden = bedsByGarden[garden.id].orEmpty()
            val growing = inGarden.flatMap { byBed[it.id].orEmpty() }
            GardenSummary(garden, inGarden, growing, garden.id in grown)
        }
    }
