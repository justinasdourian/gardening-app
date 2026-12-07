package com.gardeningapp.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.GardenRepository
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Follows one planting, so notes saved in the editor show up on its details at once. */
class HistoryDetailsViewModel(repository: GardenRepository, plantingId: Long, private val clock: Clock) : ViewModel() {
    private val today = MutableStateFlow(LocalDate.now(clock))

    // A view model stays around per planting opened, so it stops reading once its details are closed.
    val uiState: StateFlow<HistoryDetailsUiState> =
        combine(repository.observeHistoryEntry(plantingId), today) { entry, today ->
            HistoryDetailsUiState(today = today, isLoaded = true, entry = entry)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_AFTER_MILLIS),
            HistoryDetailsUiState(today = today.value),
        )

    /** Re-reads the date, so a growing planting's days stay right past midnight. */
    fun refreshToday() {
        today.value = LocalDate.now(clock)
    }

    companion object {
        private const val STOP_AFTER_MILLIS = 5_000L

        fun factory(plantingId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                HistoryDetailsViewModel((app as GardenApplication).repository, plantingId, Clock.systemDefaultZone())
            }
        }
    }
}
