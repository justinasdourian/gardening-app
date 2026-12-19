package com.gardeningapp.ui.bed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.planting.PlantingEditor
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.yard.YardMessage
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The close-up of bed [bedId]: its plantings, the selected one, and the planting sheets over it. */
class BedViewModel(
    private val bedId: Long,
    repository: GardenRepository,
    seeds: SeedRepository,
    private val clock: Clock,
) : ViewModel() {
    private val today = MutableStateFlow(LocalDate.now(clock))
    private val overlay = MutableStateFlow<PlantingOverlay>(PlantingOverlay.None)
    private val selectedId = MutableStateFlow<Long?>(null)
    private val message = MutableStateFlow<YardMessage?>(null)
    private val editor = PlantingEditor(
        repository = repository,
        seeds = seeds,
        scope = viewModelScope,
        overlay = overlay,
        message = message,
        today = { today.value },
        plantingAt = { uiState.value.plantingById(it) },
    )

    private val bed = repository.observeYard().map { beds -> beds.firstOrNull { it.id == bedId } }
    private val packets = seeds.observePackets().map { list -> list.associateBy { it.id } }

    private val bedData = combine(bed, repository.observeActivePlantings(bedId), packets, today) {
            bed,
            plantings,
            packets,
            today,
        ->
        BedUiState(isLoaded = true, bed = bed, plantings = plantings, packets = packets, today = today)
    }

    val uiState: StateFlow<BedUiState> = combine(bedData, selectedId, overlay, message) {
            data,
            selectedId,
            overlay,
            message,
        ->
        data.copy(selectedId = selectedId, overlay = overlay, message = message)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BedUiState(today = today.value))

    /** Re-reads the date, so day counts and planned plantings stay right past midnight. */
    fun refreshToday() {
        today.value = LocalDate.now(clock)
    }

    /**
     * A tap at [point] in the bed. It selects the planting under it (or the nearest within [target] units), else
     * plants a one-foot area there if one fits, else does nothing. [reach] is the magnet's reach in units.
     */
    fun tap(point: BedPoint, reach: Int, target: Int) {
        val state = uiState.value
        val bed = state.bed ?: return
        if (overlay.value != PlantingOverlay.None) return
        val areas = state.plantings.map { it.area }
        val hit = BedAreas.hit(point, areas, target)
        if (hit != null) {
            selectedId.value = state.plantings[hit].id
            return
        }
        val spot = BedAreas.spotAt(point, BedArea.bed(bed.rowCount, bed.columnCount), areas, reach) ?: return
        startPlanting(spot)
    }

    /** Plants the first open whole foot, for screen readers. Does nothing when there is none. */
    fun addFirstOpenPlanting() {
        val bed = uiState.value.bed ?: return
        val areas = uiState.value.plantings.map { it.area }
        BedAreas.firstOpenSpot(BedArea.bed(bed.rowCount, bed.columnCount), areas)?.let(::startPlanting)
    }

    fun select(plantingId: Long) {
        if (uiState.value.plantingById(plantingId) != null) selectedId.value = plantingId
    }

    fun deselect() {
        selectedId.value = null
    }

    fun dismiss() {
        overlay.value = PlantingOverlay.None
    }

    fun dismissMessage() {
        message.value = null
    }

    fun showDetails() {
        selectedId.value?.let(editor::showDetails)
    }

    /** Opens the clear dialog, or the cancel-plan one for a planned planting, for the selected planting. */
    fun startClearingSelected() {
        showDetails()
        editor.startClearing()
    }

    fun startEditing() = editor.startEditing()

    fun cancelForm() = editor.cancelForm()

    fun updateCropName(cropName: String) = editor.updateCropName(cropName)

    fun updateVariety(variety: String) = editor.updateVariety(variety)

    fun updateSowing(sowing: Sowing) = editor.updateSowing(sowing)

    fun startNewPacket() = editor.startNewPacket()

    fun closeNewPacket() = editor.closeNewPacket()

    /** Back from Add a packet with [packetId] added: the form returns with it picked. */
    fun addNewPacket(packetId: Long) = editor.addNewPacket(packetId)

    fun updatePlantCount(plantCount: Int) = editor.updatePlantCount(plantCount)

    fun updatePlantedDate(date: LocalDate) = editor.updatePlantedDate(date)

    fun pickPacket(packetId: Long) = editor.pickPacket(packetId)

    fun updateAmountLeft(amount: SeedAmount) = editor.updateAmountLeft(amount)

    fun saveAmountLeft() = editor.saveAmountLeft()

    fun save() = editor.save()

    fun startEditingNotes() = editor.startEditingNotes()

    fun updateRemovedDate(date: LocalDate) = editor.updateRemovedDate(date)

    fun updateClearNotes(notes: String) = editor.updateClearNotes(notes)

    fun saveClearNotes() = editor.saveClearNotes()

    fun cancelClearing() = editor.cancelClearing()

    fun confirmClear() = editor.confirmClear()

    private fun startPlanting(area: BedArea) {
        val bed = uiState.value.bed ?: return
        selectedId.value = null
        editor.startPlanting(bed.id, bed.name, area)
    }

    companion object {
        fun factory(bedId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val garden = app as GardenApplication
                BedViewModel(bedId, garden.repository, garden.seeds, Clock.systemDefaultZone())
            }
        }
    }
}
