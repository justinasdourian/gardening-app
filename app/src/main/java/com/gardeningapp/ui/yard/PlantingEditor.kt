package com.gardeningapp.ui.yard

import com.gardeningapp.R
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SquareOccupiedException
import com.gardeningapp.data.limitNotes
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.Square
import com.gardeningapp.ui.planting.defaultRemovalDate
import com.gardeningapp.ui.planting.isPlanned
import com.gardeningapp.ui.planting.square
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The planting half of [YardViewModel]: opening squares, the plant and edit form, and clearing. It moves
 * [overlay] between the planting sheets and dialogs,
 * posts snackbar text to [message], and reads the current plantings through [plantingAt].
 */
class PlantingEditor(
    private val repository: GardenRepository,
    private val scope: CoroutineScope,
    private val overlay: MutableStateFlow<Overlay>,
    private val message: MutableStateFlow<YardMessage?>,
    private val today: () -> LocalDate,
    private val plantingAt: (Square) -> Planting?,
) {
    private var suggestionJob: Job? = null

    fun selectSquare(square: Square) {
        if (plantingAt(square) != null) {
            overlay.value = Overlay.Details(square)
        } else {
            overlay.value = Overlay.Form(PlantingForm(square, editingPlantingId = null, plantedDate = today()))
            loadSuggestions()
        }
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
        scope.launch {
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
        val today = today()
        val removalDate = defaultRemovalDate(planting, today)
        // Removal can't be future-dated, except a planned planting, which can only come out on its planned date.
        overlay.value = Overlay.Clear(
            planting.square,
            removalDate,
            latestDate = removalDate,
            notes = planting.notes.orEmpty(),
            isCancelingPlan = planting.isPlanned(today),
        )
    }

    /** Opens the full-screen notes editor for the open square. */
    fun startEditingNotes() {
        val planting = detailsPlanting() ?: return
        overlay.value = Overlay.Notes(planting.square)
    }

    fun updateClearNotes(notes: String) {
        overlay.update { if (it is Overlay.Clear) it.copy(notes = limitNotes(notes)) else it }
    }

    /** Keeps what was typed in the clear sheet even when the square isn't cleared. */
    fun saveClearNotes() {
        val clear = overlay.value as? Overlay.Clear ?: return
        // Canceling a plan has no notes field.
        if (clear.isCancelingPlan) return
        val planting = plantingAt(clear.square) ?: return
        if (clear.notes.trimEnd() == planting.notes.orEmpty().trimEnd()) return
        scope.launch { repository.updateNotes(planting.id, clear.notes) }
    }

    fun cancelClearing() {
        val clear = overlay.value as? Overlay.Clear ?: return
        saveClearNotes()
        overlay.value = Overlay.Details(clear.square)
    }

    fun updateRemovedDate(date: LocalDate) {
        overlay.update {
            if (it is Overlay.Clear) it.copy(removedDate = minOf(date, it.latestDate), errorRes = null) else it
        }
    }

    fun confirmClear() {
        val clear = overlay.value as? Overlay.Clear ?: return
        val planting = plantingAt(clear.square) ?: run {
            overlay.value = Overlay.None
            return
        }
        scope.launch {
            try {
                if (clear.isCancelingPlan) {
                    repository.cancelPlan(planting.id, today())
                } else {
                    repository.clearSquare(planting.id, clear.removedDate, clear.notes)
                    message.value = YardMessage(R.string.message_crop_cleared, planting.cropName)
                }
                overlay.value = Overlay.None
            } catch (e: IllegalArgumentException) {
                overlay.value = clear.copy(errorRes = R.string.error_clear_failed)
            } catch (e: IllegalStateException) {
                // The plan went in at midnight while the dialog was open, so it can't be canceled any more.
                overlay.value = clear.copy(errorRes = R.string.error_clear_failed)
            }
        }
    }

    private suspend fun savePlanting(form: PlantingForm) {
        if (form.editingPlantingId == null) {
            repository.plant(
                bedId = form.square.bedId,
                row = form.square.row,
                column = form.square.column,
                cropName = form.cropName,
                variety = form.variety,
                plantCount = form.plantCount,
                plantedDate = form.plantedDate,
                seedPacketId = null,
            )
        } else {
            val existing = repository.getPlanting(form.editingPlantingId)
            repository.updatePlanting(
                plantingId = form.editingPlantingId,
                cropName = form.cropName,
                variety = form.variety,
                plantCount = form.plantCount,
                plantedDate = form.plantedDate,
                notes = existing?.notes,
                seedPacketId = existing?.seedPacketId,
            )
        }
    }

    private fun failSave(errorRes: Int) = updateForm { it.copy(isSaving = false, errorRes = errorRes) }

    /** Replaces in-flight lookups, so suggestions always match the latest text. */
    private fun loadSuggestions() {
        val form = currentForm() ?: return
        suggestionJob?.cancel()
        suggestionJob = scope.launch {
            val cropName = form.cropName.trim()
            val variety = form.variety.trim()
            val crops = repository.crops.suggestCrops(cropName).map { it.name }
                .filterNot { it.equals(cropName, ignoreCase = true) }
            val varieties = if (cropName.isEmpty()) {
                emptyList()
            } else {
                repository.crops.suggestVarieties(cropName, variety).filterNot { it.equals(variety, ignoreCase = true) }
            }
            updateForm {
                it.copy(
                    cropSuggestions = crops.take(MAX_SUGGESTIONS),
                    varietySuggestions = varieties.take(MAX_SUGGESTIONS),
                )
            }
        }
    }

    private fun detailsPlanting(): Planting? = (overlay.value as? Overlay.Details)?.let { plantingAt(it.square) }

    private fun currentForm(): PlantingForm? = (overlay.value as? Overlay.Form)?.form

    private fun updateForm(change: (PlantingForm) -> PlantingForm) {
        overlay.update { if (it is Overlay.Form) Overlay.Form(change(it.form)) else it }
    }

    private companion object {
        /** Suggestion chips shown under a field. More would push the form off screen. */
        const val MAX_SUGGESTIONS = 5
    }
}
