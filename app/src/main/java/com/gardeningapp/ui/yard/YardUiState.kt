package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.planting.isPlanned
import java.time.LocalDate

data class YardUiState(
    /** False until the first read of the database finishes, so a full yard never flashes as empty. */
    val isLoaded: Boolean = false,
    /** True on a new install until its first bed exists: the welcome shows in place of the header and empty card. */
    val isWelcoming: Boolean = false,
    val beds: List<Bed> = emptyList(),
    /** Active plantings by bed. */
    val plantings: Map<Long, List<Planting>> = emptyMap(),
    val today: LocalDate,
    val overlay: Overlay = Overlay.None,
    val mode: YardMode = YardMode.Garden,
    val message: YardMessage? = null,
) {
    /** The bed whose edit tray is open, if any. */
    val editingBed: Bed?
        get() = (mode as? YardMode.Editing)?.let { editing -> beds.firstOrNull { it.id == editing.bedId } }

    /** The new bed being placed, if any. */
    val adding: YardMode.Adding? get() = mode as? YardMode.Adding

    /** False while the outline of the new bed overlaps a bed, so it can't be added there. */
    val canAddBedHere: Boolean
        get() = adding?.let { adding -> beds.none { it.footprint.overlaps(adding.footprint) } } ?: false

    /** The bed whose plantings are outlined, if any. */
    val highlightedBed: Bed?
        get() = (mode as? YardMode.Highlight)?.let { highlight -> beds.firstOrNull { it.id == highlight.bedId } }

    /** How many plantings [bedId] has, planned ones included. */
    fun cropCount(bedId: Long): Int = plantings[bedId].orEmpty().size

    /** Plantings in [bed], and how many of those are planned, for the edit tray. */
    fun countsFor(bed: Bed): BedCounts {
        val inBed = plantings[bed.id].orEmpty()
        return BedCounts(planted = inBed.count { !it.isPlanned(today) }, planned = inBed.count { it.isPlanned(today) })
    }

    val plantedCount: Int get() = allPlantings().count { !it.isPlanned(today) }

    val plannedCount: Int get() = allPlantings().count { it.isPlanned(today) }

    private fun allPlantings(): List<Planting> = plantings.values.flatten()
}
