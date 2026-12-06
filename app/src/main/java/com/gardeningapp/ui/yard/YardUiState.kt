package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.planting.Square
import com.gardeningapp.ui.planting.isPlanned
import java.time.LocalDate

data class YardUiState(
    /** False until the first read of the database finishes, so a full yard never flashes as empty. */
    val isLoaded: Boolean = false,
    val beds: List<Bed> = emptyList(),
    /** Active plantings by bed, then by square. Squares with no entry are empty. */
    val plantings: Map<Long, Map<BedSquare, Planting>> = emptyMap(),
    val today: LocalDate,
    val overlay: Overlay = Overlay.None,
    val mode: YardMode = YardMode.Garden,
    val message: YardMessage? = null,
) {
    /** The bed whose edit tray is open, if any. */
    val editingBed: Bed?
        get() = (mode as? YardMode.Editing)?.let { editing -> beds.firstOrNull { it.id == editing.bedId } }

    /** Squares with a crop in [bed], and how many of those are planned, for the edit tray. */
    fun countsFor(bed: Bed): BedCounts {
        val inBed = plantings[bed.id].orEmpty().values
        return BedCounts(planted = inBed.count { !it.isPlanned(today) }, planned = inBed.count { it.isPlanned(today) })
    }

    /** The square the open sheet or dialog is about, outlined on the map. */
    val selectedSquare: Square?
        get() = when (overlay) {
            is Overlay.Details -> overlay.square
            is Overlay.Form -> overlay.form.square
            is Overlay.Clear -> overlay.square
            Overlay.None, is Overlay.AddBed, is Overlay.RenameBed -> null
        }

    val plantedCount: Int get() = allPlantings().count { !it.isPlanned(today) }

    val plannedCount: Int get() = allPlantings().count { it.isPlanned(today) }

    fun plantingAt(square: Square): Planting? = plantings[square.bedId]?.get(BedSquare(square.row, square.column))

    private fun allPlantings(): List<Planting> = plantings.values.flatMap { it.values }
}
