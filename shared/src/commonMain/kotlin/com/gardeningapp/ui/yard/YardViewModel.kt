package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.AppContainer
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedMove
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.timing.TimingSuggestions
import com.gardeningapp.notifications.PlantingLink
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.bed_moved
import com.gardeningapp.shared.resources.message_add_bed_tip
import com.gardeningapp.shared.resources.reminder_message_save_failed
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.MessageUndo
import com.gardeningapp.ui.gardens.observeGardenSummaries
import com.gardeningapp.ui.harvests.HarvestAnimation
import com.gardeningapp.ui.harvests.HarvestCelebrator
import com.gardeningapp.ui.harvests.HarvestEditor
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.planting.PlantingEditor
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.reminders.ReminderBook
import com.gardeningapp.ui.reminders.ReminderEditor
import com.gardeningapp.ui.reminders.ReminderSheet
import com.gardeningapp.ui.timing.TimingEditor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

class YardViewModel(
    private val repository: GardenRepository,
    seeds: SeedRepository,
    private val reminderRepository: ReminderRepository,
    private val currentDate: () -> LocalDate,
    animationSettings: AnimationSettings,
    timingSuggestions: TimingSuggestions,
    private val notices: MutableStateFlow<Message?> = MutableStateFlow(null),
) : ViewModel() {
    private val today = MutableStateFlow(currentDate())
    private val overlay = MutableStateFlow<Overlay>(Overlay.None)
    private val mode = MutableStateFlow<YardMode>(YardMode.Garden)
    private val message = MutableStateFlow<Message?>(null)
    private val reminderSheet = MutableStateFlow<ReminderSheet>(ReminderSheet.None)
    private val hasNewPlanting = MutableStateFlow(false)
    private val harvestSheet = MutableStateFlow<HarvestSheet>(HarvestSheet.None)
    private val messageUndo = MessageUndo(reminderRepository.undos, viewModelScope, message)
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

    private val plantings: StateFlow<Map<Long, List<Planting>>> = repository.observeAllPlantings()
        .map { list -> list.groupBy { it.bedId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Null until the first load has decided whether this launch is the first-run welcome. */
    private val isWelcoming = MutableStateFlow<Boolean?>(null)

    private val packets = seeds.observePackets().map { list -> list.associateBy { it.id } }

    /** The garden whose map and selection are showing, or null before there is one. */
    private val shownGarden = MutableStateFlow<Long?>(null)

    private val gardens = combine(repository.observeGardenSummaries(), repository.gardens.openGarden, ::Pair)

    private val yard = combine(repository.observeYard(), plantings, packets, today, gardens) {
            beds,
            plantings,
            packets,
            today,
            (summaries, open),
        ->
        YardUiState(
            isLoaded = true,
            beds = beds,
            plantings = plantings,
            packets = packets,
            today = today,
            gardens = summaries,
            openGarden = open,
        )
    }

    private val plantingOverlay = MutableStateFlow<PlantingOverlay>(PlantingOverlay.None)

    private val book = combine(
        reminderRepository.observeReminders(),
        reminderRepository.settings.observeUsual(),
        reminderRepository.settings.observeSaved(),
    ) { reminders, usual, saved -> ReminderBook(reminders.groupBy { it.plantingId }, usual, saved) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReminderBook())

    private val harvestLog = repository.harvests.observeActive()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Saves a planting's new place or size. */
    val mover = PlantingMover(
        repository = repository,
        scope = viewModelScope,
        message = message,
        plantingAt = { uiState.value.plantingById(it) },
        saved = plantings,
    )

    /** The planting sheets: details, the form, notes and clearing. */
    val editor: PlantingEditor = PlantingEditor(
        repository = repository,
        seeds = seeds,
        scope = viewModelScope,
        overlay = plantingOverlay,
        message = message,
        reminders = reminderRepository,
        // Read from the clock, so a form saved past midnight uses the real day.
        today = { currentDate() },
        plantingAt = { uiState.value.plantingById(it) },
        harvestsOf = { uiState.value.harvests[it].orEmpty() },
        onPlanted = {
            selection.onPlanted()
            hasNewPlanting.value = true
        },
    )

    /** Finishing, editing and adding reminders. */
    val reminders = ReminderEditor(
        reminders = reminderRepository,
        scope = viewModelScope,
        sheet = reminderSheet,
        message = message,
        today = { currentDate() },
        book = { uiState.value.reminderBook },
        plantingAt = { uiState.value.plantingById(it) },
        onPlanted = { editor.followUpPlanted(it) },
    )

    /** The animation after a harvest. */
    val celebrator = HarvestCelebrator(repository.harvests, animationSettings, viewModelScope)

    /** Logging, editing and deleting harvests. */
    val harvests = HarvestEditor(
        repository = repository.harvests,
        scope = viewModelScope,
        sheet = harvestSheet,
        message = message,
        today = { currentDate() },
        plantingAt = { uiState.value.plantingById(it) },
        harvestsOf = { uiState.value.harvests[it].orEmpty() },
        // Its details would have nothing left to show, and would come back with an Undo.
        onCleared = { editor.dismiss() },
        onLogged = celebrator::celebrate,
    )

    /** Suggested timing: asking for it, and the ZIP code sheet. */
    val timing: TimingEditor = TimingEditor(
        timing = timingSuggestions,
        scope = viewModelScope,
        message = message,
        today = { currentDate() },
        plantingAt = { uiState.value.plantingById(it) },
        showDetails = { editor.showDetails(it) },
    )

    /** What is selected on the map and the new planting being placed. */
    val selection: PlantingSelection =
        PlantingSelection(mode, plantingOverlay, editor, mover, message) { uiState.value }

    private val records = combine(reminderSheet, harvestSheet, book, harvestLog, celebrator.animation, ::Records)

    private val sheets = combine(plantingOverlay, mover.pending, records, hasNewPlanting, ::Sheets)

    private val shown = combine(yard, overlay, mode, message, isWelcoming) {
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
    }

    val uiState: StateFlow<YardUiState> = combine(shown, sheets, timing.state) { state, sheets, timing ->
        state.copy(
            plantings = state.plantings.withSpots(sheets.pending),
            plantingOverlay = sheets.planting,
            reminderBook = sheets.records.book,
            reminderSheet = sheets.records.reminder,
            harvests = sheets.records.harvestLog,
            harvestSheet = sheets.records.harvest,
            animation = sheets.records.animation,
            timing = timing,
            isAskDue = sheets.hasNewPlanting &&
                sheets.planting == PlantingOverlay.None &&
                sheets.records.reminder == ReminderSheet.None &&
                sheets.records.harvest == HarvestSheet.None &&
                timing.zoneForm == null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, YardUiState(today = today.value))

    init {
        viewModelScope.launch { decideWelcome() }
        viewModelScope.launch { showAddBedTipOnce() }
        viewModelScope.launch {
            repository.gardens.openGarden.map { it?.id }.distinctUntilChanged().collect { id ->
                // A selection or an open tray never carries over to another garden.
                if (shownGarden.value != null) leaveGarden()
                shownGarden.value = id
            }
        }
        viewModelScope.launch {
            notices.filterNotNull().collect {
                message.value = it
                notices.value = null
            }
        }
        viewModelScope.launch {
            plantings.collect { byBed ->
                val all = byBed.values.flatten()
                selection.forgetMissing(all)
                harvests.forgetMissing(all.map { it.id }.toSet())
            }
        }
    }

    /** These plantings by bed, with those still saving shown where they are going. */
    private fun Map<Long, List<Planting>>.withSpots(spots: Map<Long, PlantingSpot>) = if (spots.isEmpty()) {
        this
    } else {
        values.flatten()
            .map { planting ->
                spots[planting.id]?.let { planting.copy(bedId = it.bedId, area = it.area) } ?: planting
            }
            .groupBy { it.bedId }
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
        message.value = Message(Res.string.message_add_bed_tip)
    }

    /**
     * Decides once, on the first load, whether to welcome a new install: no flag and no beds. The flag is set
     * either way, so an upgrader with beds never sees the welcome, even after removing every bed. The welcome
     * lasts until the first bed exists.
     */
    private suspend fun decideWelcome() {
        val hasBeds = repository.observeAllBeds().first().isNotEmpty()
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

    /**
     * Opens what a notification asked for: the planting, and for "Remind me later" that reminder's calendar. A
     * planting cleared since just leaves her on the map, and an open form stays as it is, in the garden she is in.
     */
    fun open(link: PlantingLink): Job = viewModelScope.launch {
        val planting = repository.getPlanting(link.plantingId)?.takeIf { it.isActive } ?: return@launch
        // Switching gardens closes its forms, so it waits for this.
        if (uiState.value.hasOpenForm) return@launch
        repository.gardens.gardenOfBed(planting.bedId)?.let { showGarden(it) }
        val later = link.laterReminderId?.takeIf { id ->
            reminderRepository.observeReminders().first().any { it.id == id }
        }
        uiState.first {
            it.plantingById(planting.id) != null && (later == null || it.reminderBook.byId(later) != null)
        }
        if (uiState.value.hasOpenForm) return@launch
        reminders.dismiss()
        harvests.dismiss()
        editor.showDetails(planting.id)
        later?.let(reminders::open)
    }

    private suspend fun showGarden(gardenId: Long) {
        if (shownGarden.value == gardenId) return
        repository.gardens.show(gardenId)
        shownGarden.first { it == gardenId }
    }

    private fun leaveGarden() {
        mode.value = YardMode.Garden
        overlay.value = Overlay.None
        editor.dismiss()
        reminders.dismiss()
        harvests.dismiss()
        timing.zones.close()
    }

    /** Asks which garden the bed being edited should move to. */
    fun startMovingBed() {
        val bedId = (mode.value as? YardMode.Editing)?.bedId ?: return
        overlay.value = Overlay.MoveBed(bedId)
    }

    /** Moves it there, and follows it, still selected so she can put it in place. */
    fun moveBed(toGardenId: Long) {
        val bedId = (overlay.value as? Overlay.MoveBed)?.bedId ?: return
        overlay.value = Overlay.None
        viewModelScope.launch {
            val to = uiState.value.gardens.firstOrNull { it.garden.id == toGardenId }?.garden ?: return@launch
            try {
                val move = repository.gardens.moveBed(bedId, toGardenId)
                showGarden(toGardenId)
                mode.value = YardMode.Editing(bedId)
                message.value = Message(Res.string.bed_moved, listOf(move.newName, to.name), bedMove = move)
            } catch (e: IllegalArgumentException) {
                message.value = Message(Res.string.reminder_message_save_failed)
            } catch (e: IllegalStateException) {
                message.value = Message(Res.string.reminder_message_save_failed)
            }
        }
    }

    private fun undoMove(shown: Message, move: BedMove) {
        message.compareAndSet(shown, null)
        viewModelScope.launch {
            try {
                repository.gardens.undoMove(move)
                showGarden(move.fromGardenId)
                mode.value = YardMode.Editing(move.bedId)
            } catch (e: IllegalStateException) {
                message.value = Message(Res.string.reminder_message_save_failed)
            }
        }
    }

    /** Takes back what the banner reports. A planting it puts back is selected again. */
    fun undo(shown: Message) {
        celebrator.end()
        val move = shown.bedMove
        if (move != null) undoMove(shown, move) else messageUndo.undo(shown, ::reselect)
    }

    /** Unless she has opened something else meanwhile. */
    private suspend fun reselect(plantingId: Long) {
        val state = uiState.first { it.plantingById(plantingId) != null }
        val isOnMap = state.mode == YardMode.Garden || state.mode is YardMode.Highlight
        val isNothingOpen = state.overlay == Overlay.None && state.plantingOverlay == PlantingOverlay.None &&
            state.reminderSheet == ReminderSheet.None && state.harvestSheet == HarvestSheet.None
        if (isOnMap && isNothingOpen) selection.select(plantingId)
    }

    /** Re-reads the date, so day counts and planned plantings stay right past midnight. */
    fun refreshToday() {
        today.value = currentDate()
    }

    fun dismiss() {
        overlay.value = Overlay.None
    }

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

            is YardMode.PlantingSelected -> current.highlightedBedId?.let(bedRemover::startRemoving)

            is YardMode.Adding,
            is YardMode.NewPlanting,
            YardMode.Garden,
            -> Unit
        }
    }

    fun showPlantings() = bedRemover.showPlantings()

    fun stopHighlighting() = bedRemover.stopHighlighting()

    fun confirmRemoving() = bedRemover.confirmRemoving()

    private data class Sheets(
        val planting: PlantingOverlay,
        val pending: Map<Long, PlantingSpot>,
        val records: Records,
        val hasNewPlanting: Boolean,
    )

    /** What has been recorded for the plantings, and the sheets over the planting's. */
    private data class Records(
        val reminder: ReminderSheet,
        val harvest: HarvestSheet,
        val book: ReminderBook,
        val harvestLog: Map<Long, List<Harvest>>,
        val animation: HarvestAnimation?,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                YardViewModel(
                    container.repository,
                    container.seeds,
                    container.reminders,
                    ::currentDate,
                    container.animationSettings,
                    container.timing,
                    container.gardenNotices,
                )
            }
        }
    }
}
