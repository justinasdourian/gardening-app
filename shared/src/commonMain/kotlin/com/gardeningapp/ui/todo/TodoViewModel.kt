package com.gardeningapp.ui.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.AppContainer
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.timing.TimingSuggestions
import com.gardeningapp.ui.components.CalendarMark
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.MessageUndo
import com.gardeningapp.ui.components.firstDayOfWeek
import com.gardeningapp.ui.harvests.HarvestCelebrator
import com.gardeningapp.ui.harvests.HarvestEditor
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.planting.PlantingEditor
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.planting.displayName
import com.gardeningapp.ui.reminders.ReminderBook
import com.gardeningapp.ui.reminders.ReminderEditor
import com.gardeningapp.ui.reminders.ReminderSheet
import com.gardeningapp.ui.timing.TimingEditor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

/** [firstDayOfWeek] is where the phone's week starts, for "This week". */
class TodoViewModel(
    repository: GardenRepository,
    seeds: SeedRepository,
    reminderRepository: ReminderRepository,
    private val currentDate: () -> LocalDate,
    private val firstDayOfWeek: DayOfWeek,
    animationSettings: AnimationSettings,
    timingSuggestions: TimingSuggestions,
) : ViewModel() {
    private val today = MutableStateFlow(currentDate())
    private val selection = MutableStateFlow(Selection(month = today.value.yearMonth, day = today.value))
    private val message = MutableStateFlow<Message?>(null)
    private val plantingOverlay = MutableStateFlow<PlantingOverlay>(PlantingOverlay.None)
    private val reminderSheet = MutableStateFlow<ReminderSheet>(ReminderSheet.None)
    private val harvestSheet = MutableStateFlow<HarvestSheet>(HarvestSheet.None)
    private val messageUndo = MessageUndo(reminderRepository.undos, viewModelScope, message)

    /** The planting sheets, opened from a line. */
    val editor = PlantingEditor(
        repository = repository,
        seeds = seeds,
        scope = viewModelScope,
        overlay = plantingOverlay,
        message = message,
        reminders = reminderRepository,
        today = { currentDate() },
        plantingAt = { uiState.value.plantingById(it) },
        harvestsOf = { uiState.value.harvests[it].orEmpty() },
        // Planting starts on the map, never here.
        onPlanted = {},
    )

    /** Finishing, editing and deleting reminders. */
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

    /** Logging, editing and deleting harvests, from a planting's details. */
    val harvests = HarvestEditor(
        repository = repository.harvests,
        scope = viewModelScope,
        sheet = harvestSheet,
        message = message,
        today = { currentDate() },
        plantingAt = { uiState.value.plantingById(it) },
        harvestsOf = { uiState.value.harvests[it].orEmpty() },
        onCleared = { editor.dismiss() },
        onLogged = celebrator::celebrate,
    )

    /** Suggested timing: asking for it, and the ZIP code sheet. */
    val timing = TimingEditor(
        timing = timingSuggestions,
        scope = viewModelScope,
        message = message,
        today = { currentDate() },
        plantingAt = { uiState.value.plantingById(it) },
        showDetails = editor::showDetails,
    )

    private val garden = combine(
        repository.observeAllBeds(),
        repository.observeAllPlantings(),
        seeds.observePackets().map { list -> list.associateBy { it.id } },
        combine(
            reminderRepository.observeReminders(),
            reminderRepository.settings.observeUsual(),
            reminderRepository.settings.observeSaved(),
        ) { reminders, usual, saved -> ReminderBook(reminders.groupBy { it.plantingId }, usual, saved) },
        combine(today, repository.gardens.all, ::Pair),
    ) { beds, plantings, packets, book, (today, gardens) ->
        TodoUiState(
            isLoaded = true,
            today = today,
            hasPlantings = plantings.isNotEmpty(),
            plantings = plantings,
            beds = beds,
            packets = packets,
            reminderBook = book,
            gardens = gardens,
        )
    }

    private val logged = combine(
        garden,
        repository.harvests.observeActive(),
        harvestSheet,
        celebrator.animation,
    ) { state, log, sheet, animation ->
        state.copy(harvests = log, harvestSheet = sheet, animation = animation)
    }

    private val suggested = combine(logged, timing.state) { state, timing -> state.copy(timing = timing) }

    val uiState: StateFlow<TodoUiState> = combine(
        suggested,
        selection,
        message,
        plantingOverlay,
        reminderSheet,
    ) { state, selection, message, overlay, sheet ->
        state.listed(selection).copy(message = message, plantingOverlay = overlay, reminderSheet = sheet)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TodoUiState(today = today.value))

    /** Re-reads the date, so sections stay right past midnight. */
    fun refreshToday() {
        val now = currentDate()
        // A calendar left on today follows it.
        selection.update { if (it.day == today.value) it.copy(day = now, month = now.yearMonth) else it }
        today.value = now
    }

    /** Narrows To do to one garden, or shows them all again with null. */
    fun showGarden(gardenId: Long?) = selection.update {
        it.copy(gardenId = gardenId, openKey = null, unticked = emptySet())
    }

    /** The next reminder's bar covers every garden, so a tap on it, the [taps]th, shows them all. */
    fun openedFromBar(taps: Int) {
        if (taps == handledBarTaps) return
        handledBarTaps = taps
        showGarden(null)
    }

    private var handledBarTaps = 0

    fun show(view: TodoView) = selection.update { it.copy(view = view, openKey = null, unticked = emptySet()) }

    fun showMonth(month: YearMonth) = selection.update { it.copy(month = month) }

    fun showDay(day: LocalDate) = selection.update { it.copy(day = day, openKey = null, unticked = emptySet()) }

    /** Opens a line's actions, or closes them. */
    fun toggle(key: String) = selection.update {
        it.copy(openKey = key.takeIf { new -> new != it.openKey }, unticked = emptySet())
    }

    fun tick(reminderId: Long) = selection.update {
        val unticked = if (reminderId in it.unticked) it.unticked - reminderId else it.unticked + reminderId
        it.copy(unticked = unticked)
    }

    /** Marks the ticked reminders of the open group line done. */
    fun finishGroup(line: TodoLine) {
        val unticked = selection.value.unticked
        reminders.finishAll(line.entries.map { it.reminder.id }.filterNot { it in unticked })
    }

    fun cancelPlan(plantingId: Long) = editor.startCancelingPlan(plantingId, returnsToDetails = false)

    fun undo(shown: Message) {
        celebrator.end()
        messageUndo.undo(shown)
    }

    private fun TodoUiState.listed(selection: Selection): TodoUiState {
        val bedNames = beds.associate { it.id to it.name }
        // A garden removed since takes the filter with it, and one garden needs none.
        val filter = selection.gardenId?.takeIf { id -> gardens.size > 1 && gardens.any { it.id == id } }
        val named = if (gardens.size > 1 && filter == null) gardens else emptyList()
        val entries = listedEntries(plantings, bedNames, reminderBook, today)
            .inGardens(beds, named)
            .filter { filter == null || it.gardenId == filter }
        val byDay = calendarEntries(entries, selection.month)
        return copy(
            view = selection.view,
            sections = todoSections(entries, today, firstDayOfWeek),
            undated = undatedHarvests(filter),
            gardenFilter = filter,
            month = selection.month,
            day = selection.day,
            marks = byDay.mapValues { (_, onDay) -> onDay.map { it.toMark() } },
            dayLines = todoLines(byDay[selection.day].orEmpty()),
            openKey = selection.openKey,
            unticked = selection.unticked,
        )
    }

    private fun TodoUiState.undatedHarvests(filter: Long?): List<UndatedHarvest> = plantings
        .filter { filter == null || bedById(it.bedId)?.gardenId == filter }
        .sortedBy { it.id }
        .flatMap { planting ->
            reminderBook.of(planting.id)
                .filter { ReminderSchedule.needsHarvestDate(it, planting, reminderBook.usual) }
                .map { UndatedHarvest(it.id, planting.id, planting.displayName) }
        }

    private fun TodoEntry.toMark() = CalendarMark(planting.cropName, planting.variety, planting.isPlanned, isLater)

    /** What she is looking at, which the database knows nothing about. */
    private data class Selection(
        val month: YearMonth,
        val day: LocalDate,
        val view: TodoView = TodoView.List,
        val gardenId: Long? = null,
        val openKey: String? = null,
        val unticked: Set<Long> = emptySet(),
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TodoViewModel(
                    repository = container.repository,
                    seeds = container.seeds,
                    reminderRepository = container.reminders,
                    currentDate = ::currentDate,
                    firstDayOfWeek = firstDayOfWeek(),
                    animationSettings = container.animationSettings,
                    timingSuggestions = container.timing,
                )
            }
        }
    }
}
