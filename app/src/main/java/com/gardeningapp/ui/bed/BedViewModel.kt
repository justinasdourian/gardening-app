package com.gardeningapp.ui.bed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SquareOccupiedException
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BedViewModel(private val repository: GardenRepository, private val clock: Clock) : ViewModel() {
    private val bed = viewModelScope.async { repository.getOrCreateDefaultBed() }
    private val today = MutableStateFlow(LocalDate.now(clock))
    private val overlay = MutableStateFlow<Overlay>(Overlay.None)
    private var suggestionJob: Job? = null

    private val loadedBed: StateFlow<Bed?> = flow { emit(bed.await()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val plantings: StateFlow<Map<Square, Planting>> = loadedBed.filterNotNull()
        .flatMapLatest { repository.observeActivePlantings(it.id) }
        .map { list -> list.associateBy { it.square } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val uiState: StateFlow<BedUiState> = combine(loadedBed, plantings, today, overlay) {
            bed,
            plantings,
            today,
            overlay,
        ->
        BedUiState(bed, plantings, today, overlay)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BedUiState(today = today.value))

    /** Re-reads the date, so day counts and planned squares stay right past midnight. */
    fun refreshToday() {
        today.value = LocalDate.now(clock)
    }

    fun selectSquare(square: Square) {
        if (square in plantings.value) {
            overlay.value = Overlay.Details(square)
        } else {
            overlay.value = Overlay.Form(PlantingForm(square, editingPlantingId = null, plantedDate = today.value))
            loadSuggestions()
        }
    }

    fun dismiss() {
        overlay.value = Overlay.None
    }

    fun startEditing() {
        val planting = detailsPlanting() ?: return
        overlay.value = Overlay.Form(
            PlantingForm(
                square = planting.square,
                editingPlantingId = planting.id,
                plantedDate = planting.plantedDate,
                cropName = planting.cropName,
                variety = planting.variety.orEmpty(),
                plantCount = planting.plantCount,
            ),
        )
    }

    /** Editing returns to the details sheet. Planting closes, since there is nothing to show. */
    fun cancelForm() {
        val form = currentForm() ?: return
        overlay.value = if (form.isEditing) Overlay.Details(form.square) else Overlay.None
    }

    fun updateCropName(cropName: String) {
        updateForm { it.copy(cropName = cropName, errorRes = null) }
        loadSuggestions()
    }

    fun updateVariety(variety: String) {
        updateForm { it.copy(variety = variety) }
        loadSuggestions()
    }

    fun updatePlantCount(plantCount: Int) = updateForm { it.copy(plantCount = plantCount.coerceAtLeast(1)) }

    fun updatePlantedDate(date: LocalDate) = updateForm { it.copy(plantedDate = date, errorRes = null) }

    fun save() {
        val form = currentForm()?.takeIf { it.canSave } ?: return
        updateForm { it.copy(isSaving = true, errorRes = null) }
        viewModelScope.launch {
            try {
                savePlanting(form)
                overlay.value = if (form.isEditing) Overlay.Details(form.square) else Overlay.None
            } catch (e: SquareOccupiedException) {
                failSave(R.string.error_square_occupied)
            } catch (e: IllegalArgumentException) {
                failSave(R.string.error_save_failed)
            }
        }
    }

    fun startClearing() {
        val planting = detailsPlanting() ?: return
        overlay.value = Overlay.Clear(planting.square, defaultRemovalDate(planting, today.value))
    }

    fun cancelClearing() {
        val clear = overlay.value as? Overlay.Clear ?: return
        overlay.value = Overlay.Details(clear.square)
    }

    fun updateRemovedDate(date: LocalDate) {
        overlay.update { if (it is Overlay.Clear) it.copy(removedDate = date, errorRes = null) else it }
    }

    fun confirmClear() {
        val clear = overlay.value as? Overlay.Clear ?: return
        val planting = plantings.value[clear.square] ?: return dismiss()
        viewModelScope.launch {
            try {
                repository.clearSquare(planting.id, clear.removedDate)
                overlay.value = Overlay.None
            } catch (e: IllegalArgumentException) {
                overlay.value = clear.copy(errorRes = R.string.error_clear_failed)
            }
        }
    }

    private suspend fun savePlanting(form: PlantingForm) {
        if (form.editingPlantingId == null) {
            repository.plant(
                bedId = bed.await().id,
                row = form.square.row,
                column = form.square.column,
                cropName = form.cropName,
                variety = form.variety,
                plantCount = form.plantCount,
                plantedDate = form.plantedDate,
            )
        } else {
            repository.updatePlanting(
                plantingId = form.editingPlantingId,
                cropName = form.cropName,
                variety = form.variety,
                plantCount = form.plantCount,
                plantedDate = form.plantedDate,
            )
        }
    }

    private fun failSave(errorRes: Int) = updateForm { it.copy(isSaving = false, errorRes = errorRes) }

    /** Replaces in-flight lookups, so suggestions always match the latest text. */
    private fun loadSuggestions() {
        val form = currentForm() ?: return
        suggestionJob?.cancel()
        suggestionJob = viewModelScope.launch {
            val cropName = form.cropName.trim()
            val variety = form.variety.trim()
            val crops = repository.suggestCropNames(cropName)
                .filterNot { it.equals(cropName, ignoreCase = true) }
            val varieties = if (cropName.isEmpty()) {
                emptyList()
            } else {
                repository.suggestVarieties(cropName, variety).filterNot { it.equals(variety, ignoreCase = true) }
            }
            updateForm {
                it.copy(
                    cropSuggestions = crops.take(MAX_SUGGESTIONS),
                    varietySuggestions = varieties.take(MAX_SUGGESTIONS),
                )
            }
        }
    }

    private fun detailsPlanting(): Planting? = (overlay.value as? Overlay.Details)?.let { plantings.value[it.square] }

    private fun currentForm(): PlantingForm? = (overlay.value as? Overlay.Form)?.form

    private fun updateForm(change: (PlantingForm) -> PlantingForm) {
        overlay.update { if (it is Overlay.Form) Overlay.Form(change(it.form)) else it }
    }

    companion object {
        /** Suggestion chips shown under a field. More would push the form off screen. */
        const val MAX_SUGGESTIONS = 5

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                BedViewModel((app as GardenApplication).repository, Clock.systemDefaultZone())
            }
        }
    }
}
