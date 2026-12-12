package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.SeedRepository
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class SeedsViewModel(seeds: SeedRepository, private val clock: Clock) : ViewModel() {
    private val query = MutableStateFlow("")

    val uiState: StateFlow<SeedsUiState> = combine(seeds.observePackets(), query) { packets, query ->
        SeedsUiState(
            isLoaded = true,
            query = query,
            hasPackets = packets.isNotEmpty(),
            list = seedList(packets, query),
            currentYear = LocalDate.now(clock).year,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SeedsUiState())

    fun updateQuery(text: String) {
        query.value = text
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                SeedsViewModel((app as GardenApplication).seeds, Clock.systemDefaultZone())
            }
        }
    }
}
