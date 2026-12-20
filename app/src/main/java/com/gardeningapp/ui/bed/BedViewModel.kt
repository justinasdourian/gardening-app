package com.gardeningapp.ui.bed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.R
import com.gardeningapp.data.AreaOverlapException
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** The close-up of bed [bedId]: its plantings, the selected one, and the planting sheets over it. */
class BedViewModel(
    private val bedId: Long,
    private val repository: GardenRepository,
    seeds: SeedRepository,
    private val clock: Clock,
) : ViewModel() {
    private val today = MutableStateFlow(LocalDate.now(clock))
    private val overlay = MutableStateFlow<PlantingOverlay>(PlantingOverlay.None)
    private val selectedId = MutableStateFlow<Long?>(null)
    private val message = MutableStateFlow<YardMessage?>(null)
    private val pendingAreas = MutableStateFlow<Map<Long, BedArea>>(emptyMap())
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
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BedUiState(today = today.value))

    val uiState: StateFlow<BedUiState> = combine(bedData, selectedId, overlay, message, pendingAreas) {
            data,
            selectedId,
            overlay,
            message,
            pending,
        ->
        data.copy(
            plantings = data.plantings.map { planting ->
                pending[planting.id]?.let { planting.copy(area = it) } ?: planting
            },
            selectedId = selectedId,
            overlay = overlay,
            message = message,
        )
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

    /** A finger drew [area] in open ground: the form opens to plant it. */
    fun drawn(area: BedArea) {
        if (overlay.value == PlantingOverlay.None) startPlanting(area)
    }

    /**
     * Moves or resizes the planting to [area] and keeps it there on screen while it saves. If that fails the
     * planting stays where it was, and a message says why.
     */
    fun changeArea(plantingId: Long, area: BedArea, isResize: Boolean) {
        val planting = uiState.value.plantingById(plantingId) ?: return
        pendingAreas.update { it + (plantingId to area) }
        viewModelScope.launch {
            try {
                repository.changeArea(plantingId, area)
                // The write is done; hold the new area until the list the screen shows has it, so it doesn't jump back.
                withTimeoutOrNull(SETTLE_MILLIS) {
                    bedData.first { data -> data.plantingById(plantingId)?.area == area }
                }
            } catch (e: AreaOverlapException) {
                message.value = YardMessage(R.string.error_areas_overlap)
            } catch (e: IllegalArgumentException) {
                message.value = failure(isResize, planting)
            } catch (e: IllegalStateException) {
                message.value = failure(isResize, planting)
            } finally {
                pendingAreas.update { it - plantingId }
            }
        }
    }

    /** Does [nudge] to the selected planting, one inch at a time, for screen readers. */
    fun nudgeSelected(nudge: PlantingNudge) {
        val state = uiState.value
        val bed = state.bed ?: return
        val selected = state.selected ?: return
        val others = state.plantings.filter { it.id != selected.id }.map { it.area }
        val area = nudge.applyTo(selected.area, bed, others)
        if (area != selected.area) changeArea(selected.id, area, nudge.isResize)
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

    fun updateFormNotes(notes: String) = editor.updateFormNotes(notes)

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

    private fun failure(isResize: Boolean, planting: Planting) = YardMessage(
        if (isResize) R.string.error_resize_failed else R.string.error_move_failed,
        planting.cropName,
    )

    companion object {
        /** How long a saved area is held on screen while the plantings list catches up with it. */
        private const val SETTLE_MILLIS = 500L

        fun factory(bedId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val garden = app as GardenApplication
                BedViewModel(bedId, garden.repository, garden.seeds, Clock.systemDefaultZone())
            }
        }
    }
}
