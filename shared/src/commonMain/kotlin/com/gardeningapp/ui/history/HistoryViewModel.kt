package com.gardeningapp.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.AppContainer
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.currentDate
import com.gardeningapp.ui.components.GardenOption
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

    private val filter = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<HistoryUiState> = combine(datedEntries, query, repository.gardens.all, filter) {
            (date, entries),
            query,
            active,
            chosen,
        ->
        val removed = entries.filter { it.isGardenRemoved }.distinctBy { it.gardenId }
        val gardens = active.map { GardenOption(it.id, it.name) } +
            removed.map { GardenOption(it.gardenId, it.gardenName, isRemoved = true) }
        val selected = chosen?.takeIf { id -> gardens.size > 1 && gardens.any { it.id == id } }
        val shown = entries.filter { selected == null || it.gardenId == selected }
        HistoryUiState(
            isLoaded = true,
            query = query,
            hasHistory = entries.isNotEmpty(),
            years = historyYears(shown, query, date, isNamingGardens = selected == null && gardens.size > 1),
            gardens = gardens,
            gardenFilter = selected,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HistoryUiState())

    fun updateQuery(text: String) {
        query.value = text
    }

    /** Narrows History to one garden, or shows them all again with null. */
    fun showGarden(gardenId: Long?) {
        filter.value = gardenId
    }

    /** Re-reads the date, so day counts stay right past midnight. */
    fun refreshToday() {
        today.value = currentDate()
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                HistoryViewModel(container.repository, ::currentDate)
            }
        }
    }
}
