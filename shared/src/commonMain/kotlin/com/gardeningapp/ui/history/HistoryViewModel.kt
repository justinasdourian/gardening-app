package com.gardeningapp.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.currentDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate

class HistoryViewModel(repository: GardenRepository, private val currentDate: () -> LocalDate) : ViewModel() {
    private val today = MutableStateFlow(currentDate())
    private val query = MutableStateFlow("")

    // Paired with the date they were read for, so day counts never mix an old list with a new day.
    private val datedEntries = combine(today, repository.observeHistory()) { date, entries -> date to entries }

    val uiState: StateFlow<HistoryUiState> = combine(datedEntries, query) { (date, entries), query ->
        HistoryUiState(
            isLoaded = true,
            query = query,
            hasHistory = entries.isNotEmpty(),
            years = historyYears(entries, query, date),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HistoryUiState())

    fun updateQuery(text: String) {
        query.value = text
    }

    /** Re-reads the date, so day counts stay right past midnight. */
    fun refreshToday() {
        today.value = currentDate()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                HistoryViewModel((app as GardenApplication).container.repository, ::currentDate)
            }
        }
    }
}
