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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HistoryViewModel(repository: GardenRepository, private val clock: Clock) : ViewModel() {
    private val today = MutableStateFlow(LocalDate.now(clock))
    private val query = MutableStateFlow("")

    // Paired with the date they were read for, so day counts never mix an old list with a new day.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val datedEntries = today.flatMapLatest { date -> repository.observeHistory(date).map { date to it } }

    val uiState: StateFlow<HistoryUiState> = combine(datedEntries, query) { (date, entries), query ->
        HistoryUiState(
            isLoaded = true,
            query = query,
            hasHistory = entries.isNotEmpty(),
            years = historyYears(entries, query, date),
            today = date,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HistoryUiState())

    fun updateQuery(text: String) {
        query.value = text
    }

    /** Re-reads the date, so plans that have gone in appear and day counts stay right past midnight. */
    fun refreshToday() {
        today.value = LocalDate.now(clock)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                HistoryViewModel((app as GardenApplication).repository, Clock.systemDefaultZone())
            }
        }
    }
}
