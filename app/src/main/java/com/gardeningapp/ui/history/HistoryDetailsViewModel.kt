package com.gardeningapp.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.GardenRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Follows one planting, so notes saved in the editor show up on its details at once. */
class HistoryDetailsViewModel(repository: GardenRepository, plantingId: Long) : ViewModel() {
    val uiState: StateFlow<HistoryDetailsUiState> = repository.observeHistoryEntry(plantingId)
        .map { HistoryDetailsUiState(isLoaded = true, entry = it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, HistoryDetailsUiState())

    companion object {
        fun factory(plantingId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                HistoryDetailsViewModel((app as GardenApplication).repository, plantingId)
            }
        }
    }
}
