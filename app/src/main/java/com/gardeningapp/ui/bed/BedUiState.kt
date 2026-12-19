package com.gardeningapp.ui.bed

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.planting.form
import com.gardeningapp.ui.yard.YardMessage
import java.time.LocalDate

data class BedUiState(
    /** False until the first read of the database finishes. */
    val isLoaded: Boolean = false,
    /** Null while loading, and if the bed has been removed. */
    val bed: Bed? = null,
    /** The bed's active plantings, planned ones included. */
    val plantings: List<Planting> = emptyList(),
    val today: LocalDate,
    /** Every seed packet by id, for what a planting's packet says about growing it. */
    val packets: Map<Long, SeedPacket> = emptyMap(),
    val selectedId: Long? = null,
    val overlay: PlantingOverlay = PlantingOverlay.None,
    val message: YardMessage? = null,
) {
    /** The selected planting, whose tray is open. Null once it has been cleared. */
    val selected: Planting? get() = plantings.firstOrNull { it.id == selectedId }

    /** The area a new planting's open form is about, drawn as an outline. */
    val draftArea: BedArea?
        get() = overlay.form?.takeIf { !it.isEditing }?.area

    fun plantingById(id: Long): Planting? = plantings.firstOrNull { it.id == id }
}
