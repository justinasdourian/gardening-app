package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.PacketPlantedFromException
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PacketSheetViewModel(private val seeds: SeedRepository, private val packetId: Long, private val clock: Clock) :
    ViewModel() {
    val uiState: StateFlow<PacketSheetUiState> = seeds.observePacketDetails(packetId, LocalDate.now(clock))
        .map { PacketSheetUiState(details = it, isLoaded = true, currentYear = LocalDate.now(clock).year) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PacketSheetUiState())

    fun setAmount(amount: SeedAmount) {
        viewModelScope.launch { seeds.setAmount(packetId, amount) }
    }

    /** Deletes the packet unless something went in the ground from it, in which case the sheet stays as it is. */
    fun delete() {
        viewModelScope.launch {
            try {
                seeds.deletePacket(packetId, LocalDate.now(clock))
            } catch (_: PacketPlantedFromException) {
                // The sheet only offers Delete when nothing was planted, so this is a stale tap after planting.
            }
        }
    }

    companion object {
        fun factory(packetId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                PacketSheetViewModel((app as GardenApplication).seeds, packetId, Clock.systemDefaultZone())
            }
        }
    }
}
