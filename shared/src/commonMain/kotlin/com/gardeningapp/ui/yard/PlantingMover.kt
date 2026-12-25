package com.gardeningapp.ui.yard

import com.gardeningapp.data.AreaOverlapException
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.error_move_failed
import com.gardeningapp.shared.resources.error_resize_failed
import com.gardeningapp.shared.resources.message_areas_overlap
import com.gardeningapp.ui.components.Message
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.StringResource

/** How long a saved area is held on screen while the plantings list catches up with it. */
private const val SETTLE_MILLIS = 500L

/** Where a planting is: the bed and the ground it covers there. */
data class PlantingSpot(val bedId: Long, val area: BedArea)

/**
 * Saves a planting's new place or size. [pending] holds it on screen while it saves, so it never jumps back first.
 * If saving fails the planting stays as it was, and [message] says why. [plantingAt] reads what the map shows and
 * [saved] what the database holds.
 */
class PlantingMover(
    private val repository: GardenRepository,
    private val scope: CoroutineScope,
    private val message: MutableStateFlow<Message?>,
    private val plantingAt: (Long) -> Planting?,
    private val saved: StateFlow<Map<Long, List<Planting>>>,
) {
    val pending = MutableStateFlow<Map<Long, PlantingSpot>>(emptyMap())

    fun resize(plantingId: Long, area: BedArea) {
        val bedId = plantingAt(plantingId)?.bedId ?: return
        save(plantingId, PlantingSpot(bedId, area), Res.string.error_resize_failed)
    }

    fun move(plantingId: Long, bedId: Long, area: BedArea) =
        save(plantingId, PlantingSpot(bedId, area), Res.string.error_move_failed)

    private fun save(plantingId: Long, spot: PlantingSpot, failedRes: StringResource) {
        val planting = plantingAt(plantingId) ?: return
        pending.update { it + (plantingId to spot) }
        scope.launch {
            try {
                repository.changeArea(plantingId, spot.bedId, spot.area)
                withTimeoutOrNull(SETTLE_MILLIS) {
                    saved.first { map ->
                        map[spot.bedId].orEmpty().any { it.id == plantingId && it.area == spot.area }
                    }
                }
            } catch (e: AreaOverlapException) {
                message.value = Message(Res.string.message_areas_overlap)
            } catch (e: IllegalArgumentException) {
                message.value = Message(failedRes, listOf(planting.cropName))
            } catch (e: IllegalStateException) {
                message.value = Message(failedRes, listOf(planting.cropName))
            } finally {
                pending.update { it - plantingId }
            }
        }
    }
}
