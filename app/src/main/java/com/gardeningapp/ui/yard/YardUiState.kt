package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.planting.Square
import com.gardeningapp.ui.planting.isPlanned
import java.time.LocalDate

data class YardUiState(
    /** False until the first read of the database finishes, so a full yard never flashes as empty. */
    val isLoaded: Boolean = false,
    /** True on a new install until its first bed exists: the welcome shows in place of the header and empty card. */
    val isWelcoming: Boolean = false,
    val beds: List<Bed> = emptyList(),
    /** Active plantings by bed, then by square. Squares with no entry are empty. */
    val plantings: Map<Long, Map<BedSquare, Planting>> = emptyMap(),
    val today: LocalDate,
    /** Every seed packet by id, for what a planting's packet says about growing it. */
    val packets: Map<Long, SeedPacket> = emptyMap(),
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

    /** The bed whose planted squares are outlined, if any. */
    val highlightedBed: Bed?
        get() = (mode as? YardMode.Highlight)?.let { highlight -> beds.firstOrNull { it.id == highlight.bedId } }

    /** How many squares in [bedId] have a crop, planned ones included. */
    fun cropCount(bedId: Long): Int = plantings[bedId].orEmpty().size

    /** Squares with a crop in [bed], and how many of those are planned, for the edit tray. */
    fun countsFor(bed: Bed): BedCounts {
        val inBed = plantings[bed.id].orEmpty().values
        return BedCounts(planted = inBed.count { !it.isPlanned(today) }, planned = inBed.count { it.isPlanned(today) })
    }

    /** The square the open sheet or dialog is about, outlined on the map. */
    val selectedSquare: Square?
        get() = when (overlay) {
            is Overlay.Details -> overlay.square

            is Overlay.Notes -> overlay.square

            is Overlay.Form -> overlay.form.square

            is Overlay.Clear -> overlay.square

            Overlay.None,
            is Overlay.AmountLeft,
            is Overlay.RenameBed,
            is Overlay.RemoveBed,
            is Overlay.RemoveBlocked,
            Overlay.YardFull,
            -> null
        }

    val plantedCount: Int get() = allPlantings().count { !it.isPlanned(today) }

    val plannedCount: Int get() = allPlantings().count { it.isPlanned(today) }

    fun plantingAt(square: Square): Planting? = plantings[square.bedId]?.get(BedSquare(square.row, square.column))

    private fun allPlantings(): List<Planting> = plantings.values.flatMap { it.values }
}
