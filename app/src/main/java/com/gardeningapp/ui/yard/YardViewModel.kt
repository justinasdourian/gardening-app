package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.R
import com.gardeningapp.data.BedLimitException
import com.gardeningapp.data.BedOverlapException
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
import com.gardeningapp.data.YardCell
import com.gardeningapp.ui.planting.Square
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class YardViewModel(private val repository: GardenRepository, private val clock: Clock) : ViewModel() {
    private val today = MutableStateFlow(LocalDate.now(clock))
    private val overlay = MutableStateFlow<Overlay>(Overlay.None)
    private val editor = PlantingEditor(
        repository = repository,
        scope = viewModelScope,
        overlay = overlay,
        today = { today.value },
        plantingAt = { uiState.value.plantingAt(it) },
    )

    private val plantings: StateFlow<Map<Long, Map<BedSquare, Planting>>> = repository.observeYardPlantings()
        .map { list ->
            list.groupBy { it.bedId }.mapValues { (_, inBed) -> inBed.associateBy { BedSquare(it.row, it.column) } }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val uiState: StateFlow<YardUiState> = combine(repository.observeYard(), plantings, today, overlay) {
            beds,
            plantings,
            today,
            overlay,
        ->
        YardUiState(isLoaded = true, beds = beds, plantings = plantings, today = today, overlay = overlay)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, YardUiState(today = today.value))

    /** Re-reads the date, so day counts and planned squares stay right past midnight. */
    fun refreshToday() {
        today.value = LocalDate.now(clock)
    }

    fun dismiss() {
        overlay.value = Overlay.None
    }

    fun selectSquare(square: Square) = editor.selectSquare(square)

    fun startEditing() = editor.startEditing()

    fun cancelForm() = editor.cancelForm()

    fun updateCropName(cropName: String) = editor.updateCropName(cropName)

    fun updateVariety(variety: String) = editor.updateVariety(variety)

    fun updatePlantCount(plantCount: Int) = editor.updatePlantCount(plantCount)

    fun updatePlantedDate(date: LocalDate) = editor.updatePlantedDate(date)

    fun save() = editor.save()

    fun startClearing() = editor.startClearing()

    fun cancelClearing() = editor.cancelClearing()

    fun updateRemovedDate(date: LocalDate) = editor.updateRemovedDate(date)

    fun confirmClear() = editor.confirmClear()

    fun startAddingBed() {
        viewModelScope.launch {
            overlay.value = Overlay.AddBed(AddBedForm(name = repository.nextDefaultBedName()))
        }
    }

    fun updateNewBedName(name: String) = updateAddForm { it.copy(name = name, errorRes = null) }

    fun updateNewBedSize(width: Int, length: Int) = updateAddForm { it.withSize(width, length).copy(errorRes = null) }

    /** Adds the bed at the free spot nearest [near], the yard cell at the middle of the map. */
    fun addBed(near: YardCell) {
        val form = (overlay.value as? Overlay.AddBed)?.form?.takeIf { it.canAdd } ?: return
        updateAddForm { it.copy(isSaving = true, errorRes = null) }
        viewModelScope.launch {
            try {
                val placement = repository.findOpenPlacement(rowCount = form.length, columnCount = form.width, near)
                repository.addBed(form.name, rowCount = form.length, columnCount = form.width, placement)
                overlay.value = Overlay.None
            } catch (e: BedLimitException) {
                failAdd(R.string.error_bed_limit)
            } catch (e: BedOverlapException) {
                failAdd(R.string.error_add_bed_failed)
            } catch (e: IllegalArgumentException) {
                failAdd(R.string.error_add_bed_failed)
            }
        }
    }

    private fun failAdd(errorRes: Int) = updateAddForm { it.copy(isSaving = false, errorRes = errorRes) }

    private fun updateAddForm(change: (AddBedForm) -> AddBedForm) {
        overlay.update { if (it is Overlay.AddBed) Overlay.AddBed(change(it.form)) else it }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                YardViewModel((app as GardenApplication).repository, Clock.systemDefaultZone())
            }
        }
    }
}
