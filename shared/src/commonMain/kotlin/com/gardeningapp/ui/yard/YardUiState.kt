package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.Garden
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.gardens.GardenSummary
import com.gardeningapp.ui.harvests.HarvestAnimation
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.reminders.ReminderBook
import com.gardeningapp.ui.reminders.ReminderSheet
import com.gardeningapp.ui.timing.TimingState
import kotlinx.datetime.LocalDate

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
    val message: Message? = null,
    /** Every seed packet by id, for what a planting's packet says about growing it. */
    val packets: Map<Long, SeedPacket> = emptyMap(),
    /** The planting sheet or dialog over the map. */
    val plantingOverlay: PlantingOverlay = PlantingOverlay.None,
    /** Every planting's reminders, her usual timing and her list. */
    val reminderBook: ReminderBook = ReminderBook(),
    /** The reminder sheet or dialog on top of everything. */
    val reminderSheet: ReminderSheet = ReminderSheet.None,
    /** The logged harvests of the plantings on the map, oldest first. */
    val harvests: Map<Long, List<Harvest>> = emptyMap(),
    /** The harvest sheet, on top of everything else. */
    val harvestSheet: HarvestSheet = HarvestSheet.None,
    /** A planting was just saved and nothing is open over the map, so she may be asked about notifications. */
    val isAskDue: Boolean = false,
    /** The animation after a harvest, or null. */
    val animation: HarvestAnimation? = null,
    val timing: TimingState = TimingState(),
    /** Every garden, oldest first. */
    val gardens: List<GardenSummary> = emptyList(),
    /** The garden whose map this is, or null before there is one. */
    val openGarden: Garden? = null,
) {
    /** Garden names and the switcher show once she has two. */
    val hasGardens: Boolean get() = gardens.size > 1

    /** The name of the garden [gardenId], or null when it is the one on the map. */
    fun gardenNameElsewhere(gardenId: Long): String? = gardens.takeIf {
        hasGardens
    }?.firstOrNull { it.garden.id == gardenId && gardenId != openGarden?.id }?.garden?.name

    /** True while a sheet holds something she may be typing, which opening anything else would lose. */
    val hasOpenForm: Boolean
        get() = plantingOverlay is PlantingOverlay.Form ||
            plantingOverlay is PlantingOverlay.NewPacket ||
            plantingOverlay is PlantingOverlay.Clear ||
            plantingOverlay is PlantingOverlay.Notes ||
            reminderSheet is ReminderSheet.Add ||
            reminderSheet is ReminderSheet.Edit ||
            harvestSheet != HarvestSheet.None ||
            timing.zoneForm != null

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
        get() {
            val bedId = when (mode) {
                is YardMode.Highlight -> mode.bedId
                is YardMode.PlantingSelected -> mode.highlightedBedId
                else -> null
            }
            return beds.firstOrNull { it.id == bedId }
        }

    /** The selected planting, whose tray is open. */
    val selected: Planting? get() = (mode as? YardMode.PlantingSelected)?.let { plantingById(it.plantingId) }

    /** The new planting being sized, if any. */
    val newPlanting: YardMode.NewPlanting? get() = mode as? YardMode.NewPlanting

    fun plantingById(id: Long): Planting? = allPlantings().firstOrNull { it.id == id }

    fun bedById(id: Long): Bed? = beds.firstOrNull { it.id == id }

    /** True when the edit tray or a planting's tray covers the bottom of the map. */
    val isTrayOpen: Boolean get() = editingBed != null || selected != null || newPlanting != null

    /** How many plantings [bedId] has, planned ones included. */
    fun cropCount(bedId: Long): Int = plantings[bedId].orEmpty().size

    /** Plantings in [bed], and how many of those are planned, for the edit tray. */
    fun countsFor(bed: Bed): BedCounts {
        val inBed = plantings[bed.id].orEmpty()
        return BedCounts(planted = inBed.count { !it.isPlanned }, planned = inBed.count { it.isPlanned })
    }

    /** For the header, which counts the garden on the map. [plantings] holds every garden's. */
    val plantedCount: Int get() = shownPlantings().count { !it.isPlanned }

    val plannedCount: Int get() = shownPlantings().count { it.isPlanned }

    private fun shownPlantings(): List<Planting> = beds.flatMap { plantings[it.id].orEmpty() }

    private fun allPlantings(): List<Planting> = plantings.values.flatten()
}
