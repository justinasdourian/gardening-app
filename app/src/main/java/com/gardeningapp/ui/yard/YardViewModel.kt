package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.R
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.YardCell
import com.gardeningapp.ui.planting.Square
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class YardViewModel(private val repository: GardenRepository, seeds: SeedRepository, private val clock: Clock) :
    ViewModel() {
    private val today = MutableStateFlow(LocalDate.now(clock))
    private val overlay = MutableStateFlow<Overlay>(Overlay.None)
    private val mode = MutableStateFlow<YardMode>(YardMode.Garden)
    private val message = MutableStateFlow<YardMessage?>(null)
    private val editor = PlantingEditor(
        repository = repository,
        seeds = seeds,
        scope = viewModelScope,
        overlay = overlay,
        message = message,
        today = { today.value },
        plantingAt = { uiState.value.plantingAt(it) },
    )
    private val bedEditor = BedEditor(repository, viewModelScope, mode, overlay, message) { uiState.value.beds }
    private val bedRemover = BedRemover(
        repository = repository,
        scope = viewModelScope,
        mode = mode,
        overlay = overlay,
        message = message,
        beds = { uiState.value.beds },
        cropCount = { uiState.value.cropCount(it) },
        today = { today.value },
    )

    private val plantings: StateFlow<Map<Long, Map<BedSquare, Planting>>> = repository.observeYardPlantings()
        .map { list ->
            list.groupBy { it.bedId }.mapValues { (_, inBed) -> inBed.associateBy { BedSquare(it.row, it.column) } }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Null until the first load has decided whether this launch is the first-run welcome. */
    private val isWelcoming = MutableStateFlow<Boolean?>(null)

    private val packets = seeds.observePackets().map { list -> list.associateBy { it.id } }

    private val yard = combine(repository.observeYard(), plantings, today, packets) { beds, plantings, today, packets ->
        YardUiState(isLoaded = true, beds = beds, plantings = plantings, today = today, packets = packets)
    }

    val uiState: StateFlow<YardUiState> = combine(yard, overlay, mode, message, isWelcoming) {
            yard,
            overlay,
            mode,
            message,
            welcoming,
        ->
        yard.copy(
            isLoaded = welcoming != null,
            isWelcoming = welcoming == true,
            overlay = overlay,
            mode = mode,
            message = message,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, YardUiState(today = today.value))

    init {
        viewModelScope.launch { decideWelcome() }
        viewModelScope.launch { showAddBedTipOnce() }
    }

    /**
     * Tells the user once, when the yard has a bed and nothing else is going on, that beds are added by pressing
     * and holding open ground. Upgraders lose the Add button, so they see it too.
     */
    private suspend fun showAddBedTipOnce() {
        if (repository.hasSeenAddBedTip.first()) return
        uiState.first {
            it.isLoaded && !it.isWelcoming && it.beds.isNotEmpty() && it.mode == YardMode.Garden &&
                it.overlay == Overlay.None && it.message == null
        }
        repository.markAddBedTipSeen()
        message.value = YardMessage(R.string.message_add_bed_tip)
    }

    /**
     * Decides once, on the first load, whether to welcome a new install: no flag and no beds. The flag is set
     * either way, so an upgrader with beds never sees the welcome, even after removing every bed. The welcome
     * lasts until the first bed exists.
     */
    private suspend fun decideWelcome() {
        val hasBeds = repository.observeYard().first().isNotEmpty()
        val hasSeen = repository.hasSeenWelcome.first()
        // The flag is written before the decision is shown, so a launch that dies mid-welcome never replays it.
        if (!hasSeen) repository.markWelcomeSeen()
        val isWelcome = !hasSeen && !hasBeds
        isWelcoming.value = isWelcome
        if (isWelcome) {
            repository.observeYard().first { it.isNotEmpty() }
            isWelcoming.value = false
        }
    }

    /** Re-reads the date, so day counts and planned squares stay right past midnight. */
    fun refreshToday() {
        today.value = LocalDate.now(clock)
    }

    fun dismiss() {
        overlay.value = Overlay.None
    }

    /** Squares can't be opened while a bed is being edited. */
    fun selectSquare(square: Square) {
        if (mode.value !is YardMode.Editing) editor.selectSquare(square)
    }

    fun startEditing() = editor.startEditing()

    fun cancelForm() = editor.cancelForm()

    fun updateCropName(cropName: String) = editor.updateCropName(cropName)

    fun updateVariety(variety: String) = editor.updateVariety(variety)

    fun updatePlantCount(plantCount: Int) = editor.updatePlantCount(plantCount)

    fun updatePlantedDate(date: LocalDate) = editor.updatePlantedDate(date)

    fun pickPacket(packetId: Long) = editor.pickPacket(packetId)

    fun updateAmountLeft(amount: SeedAmount) = editor.updateAmountLeft(amount)

    fun saveAmountLeft() = editor.saveAmountLeft()

    fun save() = editor.save()

    fun startClearing() = editor.startClearing()

    fun cancelClearing() = editor.cancelClearing()

    fun saveClearNotes() = editor.saveClearNotes()

    fun startEditingNotes() = editor.startEditingNotes()

    fun updateRemovedDate(date: LocalDate) = editor.updateRemovedDate(date)

    fun updateClearNotes(notes: String) = editor.updateClearNotes(notes)

    fun confirmClear() = editor.confirmClear()

    fun startAdding(at: YardCell) = bedEditor.startAdding(at)

    fun startAddingInOpenGround(near: YardCell) = bedEditor.startAddingInOpenGround(near)

    fun moveAdding(placement: BedPlacement) = bedEditor.moveAdding(placement)

    fun resizeAdding(width: Int, length: Int) = bedEditor.resizeAdding(width, length)

    fun cancelAdding() = bedEditor.cancelAdding()

    fun confirmAdding() = bedEditor.confirmAdding()

    fun editBed(bedId: Long) = bedEditor.edit(bedId)

    fun finishEditing() = bedEditor.finishEditing()

    fun dragBed(bedId: Long, placement: BedPlacement) = bedEditor.drag(bedId, placement)

    fun dropBed() = bedEditor.drop()

    fun rotateBed() = bedEditor.rotate()

    fun startRenamingBed() = bedEditor.startRenaming()

    fun updateRename(name: String) = bedEditor.updateRename(name)

    fun confirmRename() = bedEditor.confirmRename()

    fun dismissMessage() = bedEditor.dismissMessage()

    /** Asks to remove the bed being edited, or the one whose squares are outlined. */
    fun removeBed() {
        when (val current = mode.value) {
            is YardMode.Editing -> bedRemover.startRemoving(current.bedId)

            is YardMode.Highlight -> bedRemover.startRemoving(current.bedId)

            is YardMode.Adding,
            YardMode.Garden,
            -> Unit
        }
    }

    fun showSquares() = bedRemover.showSquares()

    fun stopHighlighting() = bedRemover.stopHighlighting()

    fun confirmRemoving() = bedRemover.confirmRemoving()

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val garden = app as GardenApplication
                YardViewModel(garden.repository, garden.seeds, Clock.systemDefaultZone())
            }
        }
    }
}
