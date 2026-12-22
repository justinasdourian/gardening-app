package com.gardeningapp.ui.yard

import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedNotEmptyException
import com.gardeningapp.data.BedRemoval
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.ui.components.Message
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Removing a bed: asks first, explains when crops block it, outlines those crops on request, and tells the
 * user what happened. [cropCount] says how many plantings a bed has right now.
 */
class BedRemover(
    private val repository: GardenRepository,
    private val scope: CoroutineScope,
    private val mode: MutableStateFlow<YardMode>,
    private val overlay: MutableStateFlow<Overlay>,
    private val message: MutableStateFlow<Message?>,
    private val beds: () -> List<Bed>,
    private val cropCount: (bedId: Long) -> Int,
    private val today: () -> LocalDate,
) {
    /** Asks to remove [bedId], or explains why it can't be while it has crops. */
    fun startRemoving(bedId: Long) {
        if (beds().none { it.id == bedId }) return
        if (cropCount(bedId) > 0) {
            overlay.value = Overlay.RemoveBlocked(bedId)
            return
        }
        scope.launch {
            overlay.value = Overlay.RemoveBed(bedId, hasHistory = repository.hasPlantingHistory(bedId))
        }
    }

    /** Leaves the blocked-removal dialog for the map, with the bed's crops outlined. */
    fun showPlantings() {
        val blocked = overlay.value as? Overlay.RemoveBlocked ?: return
        overlay.value = Overlay.None
        mode.value = YardMode.Highlight(blocked.bedId)
    }

    fun stopHighlighting() {
        when (val current = mode.value) {
            is YardMode.Highlight -> mode.value = YardMode.Garden
            is YardMode.PlantingSelected -> mode.value = current.copy(highlightedBedId = null)
            else -> Unit
        }
    }

    fun confirmRemoving() {
        val removing = overlay.value as? Overlay.RemoveBed ?: return
        val bed = beds().firstOrNull { it.id == removing.bedId } ?: return
        scope.launch {
            try {
                val removal = repository.removeBed(bed.id, today())
                overlay.value = Overlay.None
                mode.value = YardMode.Garden
                val textRes = when (removal) {
                    BedRemoval.Deleted -> R.string.message_bed_removed
                    BedRemoval.Archived -> R.string.message_bed_archived
                }
                message.value = Message(textRes, listOf(bed.name))
            } catch (e: BedNotEmptyException) {
                // A crop was planned in between, so the answer to "is it empty?" changed.
                overlay.value = Overlay.RemoveBlocked(bed.id)
            }
        }
    }
}
