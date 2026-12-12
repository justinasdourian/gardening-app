package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.CropNames
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PacketFormViewModel(private val seeds: SeedRepository, clock: Clock) : ViewModel() {
    private val yearRange = SeedRepository.MIN_YEAR..(LocalDate.now(clock).year + 1)
    private val state = MutableStateFlow(PacketFormUiState(yearRange = yearRange))
    val uiState: StateFlow<PacketFormUiState> = state.asStateFlow()

    /** Starts the form with a crop typed in, unless the gardener has already typed one. */
    fun prefillCrop(name: String) {
        state.update { if (it.cropName.isEmpty()) it.copy(cropName = name) else it }
    }

    fun updateCrop(text: String) = state.update { it.copy(cropName = text) }

    fun updateVariety(text: String) = state.update { it.copy(variety = text) }

    fun updateYear(text: String) = state.update {
        it.copy(yearText = digits(text, MAX_YEAR_DIGITS), isYearInvalid = false)
    }

    fun updateCount(text: String) =
        state.update { it.copy(countText = digits(text, MAX_COUNT_DIGITS), isCountInvalid = false) }

    fun updateAmount(amount: SeedAmount) = state.update { it.copy(amount = amount) }

    fun updateSource(text: String) = state.update { it.copy(source = text) }

    fun updateNotes(text: String) = state.update { it.copy(notes = text) }

    /** Saves the packet and calls [onSaved] with what was saved. A bad year or count is flagged instead. */
    fun save(onSaved: (SavedPacket) -> Unit) {
        val form = state.value
        if (!form.canSave) return
        val year = form.yearText.toIntOrNull()
        val count = form.countText.toIntOrNull()
        val isYearInvalid = form.yearText.isNotEmpty() && year !in yearRange
        val isCountInvalid = form.countText.isNotEmpty() && count !in SeedRepository.SEED_COUNT_RANGE
        if (isYearInvalid || isCountInvalid) {
            state.update { it.copy(isYearInvalid = isYearInvalid, isCountInvalid = isCountInvalid) }
            return
        }
        state.update { it.copy(isSaving = true, isSaveFailed = false) }
        viewModelScope.launch {
            val crop = CropNames.clean(form.cropName).replaceFirstChar { it.uppercase() }
            val draft = PacketDraft(crop, form.variety, year, form.amount, count, form.source, form.notes)
            try {
                seeds.addPacket(draft)
                onSaved(SavedPacket(CropNames.cleanVariety(form.variety) ?: crop, year))
            } catch (_: IllegalArgumentException) {
                state.update { it.copy(isSaving = false, isSaveFailed = true) }
            }
        }
    }

    private fun digits(text: String, max: Int): String = text.filter(Char::isDigit).take(max)

    companion object {
        private const val MAX_YEAR_DIGITS = 4
        private const val MAX_COUNT_DIGITS = 6

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                PacketFormViewModel((app as GardenApplication).seeds, Clock.systemDefaultZone())
            }
        }
    }
}
