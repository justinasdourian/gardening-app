package com.gardeningapp.ui.yard

import com.gardeningapp.R
import com.gardeningapp.data.AreaOverlapException
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** How long a saved area is held on screen while the plantings list catches up with it. */
private const val SETTLE_MILLIS = 500L

/**
 * Saves a planting's new size. [pending] holds it on screen while it saves, so it never jumps back first. If saving
 * fails the planting stays as it was, and [message] says why. [plantingAt] reads what the map shows and [saved] what
 * the database holds.
 */
class PlantingMover(
    private val repository: GardenRepository,
    private val scope: CoroutineScope,
    private val message: MutableStateFlow<YardMessage?>,
    private val plantingAt: (Long) -> Planting?,
    private val saved: StateFlow<Map<Long, List<Planting>>>,
) {
    val pending = MutableStateFlow<Map<Long, BedArea>>(emptyMap())

    fun resize(plantingId: Long, area: BedArea) {
        val planting = plantingAt(plantingId) ?: return
        pending.update { it + (plantingId to area) }
        scope.launch {
            try {
                repository.changeArea(plantingId, area)
                withTimeoutOrNull(SETTLE_MILLIS) {
                    saved.first { map -> map.values.flatten().any { it.id == plantingId && it.area == area } }
                }
            } catch (e: AreaOverlapException) {
                message.value = YardMessage(R.string.error_areas_overlap)
            } catch (e: IllegalArgumentException) {
                message.value = YardMessage(R.string.error_resize_failed, planting.cropName)
            } catch (e: IllegalStateException) {
                message.value = YardMessage(R.string.error_resize_failed, planting.cropName)
            } finally {
                pending.update { it - plantingId }
            }
        }
    }
}
