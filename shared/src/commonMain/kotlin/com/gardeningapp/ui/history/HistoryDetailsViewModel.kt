package com.gardeningapp.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.AppContainer
import com.gardeningapp.data.AreaOverlapException
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.CropDetails
import com.gardeningapp.data.CropNameTakenException
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.VarietyNameTakenException
import com.gardeningapp.data.currentDate
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.message_clear_undone
import com.gardeningapp.shared.resources.reminder_message_save_failed
import com.gardeningapp.shared.resources.reminder_message_undo_failed
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.MessageUndo
import com.gardeningapp.ui.harvests.HarvestEditor
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.planting.displayName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** Follows one planting, so notes saved in the editor or a rename show up on its details at once. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryDetailsViewModel(
    private val repository: GardenRepository,
    private val seeds: SeedRepository,
    private val plantingId: Long,
    private val currentDate: () -> LocalDate,
) : ViewModel() {
    private val crops = repository.crops
    private val today = MutableStateFlow(currentDate())
    private val message = MutableStateFlow<Message?>(null)
    private val messageUndo = MessageUndo(repository.undos, viewModelScope, message)
    private val harvestSheet = MutableStateFlow<HarvestSheet>(HarvestSheet.None)

    /** Editing and deleting the planting's harvests. */
    val harvests = HarvestEditor(
        repository = repository.harvests,
        scope = viewModelScope,
        sheet = harvestSheet,
        message = message,
        today = { currentDate() },
        plantingAt = { id -> uiState.value.entry?.planting?.takeIf { it.id == id } },
        harvestsOf = { uiState.value.harvests },
    )

    /** Whether its ground is free to put it back on: the bed is on the map and nothing growing or planned overlaps. */
    private val openGround: Flow<(Planting) -> Boolean> =
        combine(repository.observeAllBeds(), repository.observeAllPlantings()) { beds, active ->
            { planting: Planting ->
                beds.any { it.id == planting.bedId } &&
                    active.none { it.bedId == planting.bedId && BedAreas.overlaps(it.area, planting.area) }
            }
        }

    // A view model stays around per planting opened, so it stops reading once its details are closed.
    val uiState: StateFlow<HistoryDetailsUiState> = combine(
        repository.observeHistoryEntry(plantingId).flatMapLatest { entry -> withNames(entry) }
            .combine(repository.gardens.all) { loaded, gardens ->
                loaded.copy(isNamingGarden = gardens.size > 1 || loaded.entry?.isGardenRemoved == true)
            },
        openGround,
        today,
        message,
        combine(repository.harvests.observeForPlanting(plantingId), harvestSheet, ::Pair),
    ) { loaded, isOpen, today, message, (log, sheet) ->
        val planting = loaded.entry?.planting
        HistoryDetailsUiState(
            today = today,
            isLoaded = true,
            entry = loaded.entry,
            seedPacket = loaded.seedPacket,
            crop = loaded.crop,
            cropNames = loaded.cropNames,
            canUndoClear = planting != null && !planting.isActive && isOpen(planting),
            message = message,
            harvests = log,
            harvestSheet = sheet,
            isNamingGarden = loaded.isNamingGarden,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_AFTER_MILLIS),
        HistoryDetailsUiState(today = today.value),
    )

    /** Re-reads the date, so a growing planting's days stay right past midnight. */
    fun refreshToday() {
        today.value = currentDate()
    }

    /** Puts the cleared planting back on its ground. */
    fun undoClear() {
        val planting = uiState.value.entry?.planting ?: return
        val name = listOf(planting.displayName)
        viewModelScope.launch {
            try {
                val undo = repository.undoClear(plantingId)
                message.value = Message(Res.string.message_clear_undone, name, undo)
            } catch (_: AreaOverlapException) {
                // Something claimed the ground since the button was drawn.
                message.value = Message(Res.string.reminder_message_undo_failed, name)
            } catch (_: IllegalStateException) {
                message.value = Message(Res.string.reminder_message_save_failed)
            }
        }
    }

    fun undo(shown: Message) = messageUndo.undo(shown)

    fun dismissMessage(shown: Message) {
        message.compareAndSet(shown, null)
    }

    /** Renames the planting's crop everywhere. A name another crop took meanwhile changes nothing. */
    fun renameCrop(name: String) {
        val cropId = uiState.value.entry?.planting?.cropId ?: return
        viewModelScope.launch {
            try {
                crops.renameCrop(cropId, name)
            } catch (_: CropNameTakenException) {
                // The dialog already refuses taken names, so this is a rename racing another change.
            }
        }
    }

    /** Renames the planting's variety on every planting of its crop. A name taken meanwhile changes nothing. */
    fun renameVariety(name: String) {
        val planting = uiState.value.entry?.planting ?: return
        val from = planting.variety ?: return
        viewModelScope.launch {
            try {
                crops.renameVariety(planting.cropId, from, name)
            } catch (_: VarietyNameTakenException) {
                // The dialog already refuses taken names, so this is a rename racing another change.
            }
        }
    }

    private fun withNames(entry: HistoryEntry?): Flow<Loaded> {
        val planting = entry?.planting ?: return flowOf(Loaded())
        val packet = planting.seedPacketId?.let(seeds::observePacket) ?: flowOf(null)
        return combine(crops.observeCropDetails(planting.cropId), crops.observeCropNames(), packet) {
                crop,
                names,
                seedPacket,
            ->
            Loaded(entry, seedPacket, crop, names)
        }
    }

    private data class Loaded(
        val entry: HistoryEntry? = null,
        val seedPacket: SeedPacket? = null,
        val crop: CropDetails? = null,
        val cropNames: List<String> = emptyList(),
        val isNamingGarden: Boolean = false,
    )

    companion object {
        private const val STOP_AFTER_MILLIS = 5_000L

        fun factory(container: AppContainer, plantingId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                HistoryDetailsViewModel(container.repository, container.seeds, plantingId, ::currentDate)
            }
        }
    }
}
