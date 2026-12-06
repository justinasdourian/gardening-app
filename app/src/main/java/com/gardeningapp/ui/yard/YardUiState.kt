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
) {
    /** The square the open sheet or dialog is about, outlined on the map. */
    val selectedSquare: Square?
        get() = when (overlay) {
            is Overlay.Details -> overlay.square
            is Overlay.Form -> overlay.form.square
            is Overlay.Clear -> overlay.square
            Overlay.None, is Overlay.AddBed -> null
        }

    val plantedCount: Int get() = allPlantings().count { !it.isPlanned(today) }

    val plannedCount: Int get() = allPlantings().count { it.isPlanned(today) }

    fun plantingAt(square: Square): Planting? = plantings[square.bedId]?.get(BedSquare(square.row, square.column))

    private fun allPlantings(): List<Planting> = plantings.values.flatMap { it.values }
}
