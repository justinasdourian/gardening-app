package com.gardeningapp.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.CropDetails
import com.gardeningapp.data.CropNameTakenException
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.VarietyNameTakenException
import java.time.Clock
import java.time.LocalDate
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

/** Follows one planting, so notes saved in the editor or a rename show up on its details at once. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryDetailsViewModel(
    repository: GardenRepository,
    private val seeds: SeedRepository,
    private val plantingId: Long,
    private val clock: Clock,
) : ViewModel() {
    private val crops = repository.crops
    private val today = MutableStateFlow(LocalDate.now(clock))

    // A view model stays around per planting opened, so it stops reading once its details are closed.
    val uiState: StateFlow<HistoryDetailsUiState> = combine(
        repository.observeHistoryEntry(plantingId).flatMapLatest { entry -> withNames(entry) },
        today,
    ) { loaded, today ->
        HistoryDetailsUiState(
            today = today,
            isLoaded = true,
            entry = loaded.entry,
            seedPacket = loaded.seedPacket,
            crop = loaded.crop,
            cropNames = loaded.cropNames,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_AFTER_MILLIS),
        HistoryDetailsUiState(today = today.value),
    )

    /** Re-reads the date, so a growing planting's days stay right past midnight. */
    fun refreshToday() {
        today.value = LocalDate.now(clock)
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
    )

    companion object {
        private const val STOP_AFTER_MILLIS = 5_000L

        fun factory(plantingId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as GardenApplication
                HistoryDetailsViewModel(app.repository, app.seeds, plantingId, Clock.systemDefaultZone())
            }
        }
    }
}
