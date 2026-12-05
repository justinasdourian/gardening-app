package com.gardeningapp.ui.bed

import androidx.annotation.StringRes
import com.gardeningapp.data.Bed
import com.gardeningapp.data.Planting
import java.time.LocalDate

/** One square of the bed. Zero-based, like the data layer. */
data class Square(val row: Int, val column: Int)

data class BedUiState(
    /** Null until the bed has loaded. */
    val bed: Bed? = null,
    /** Active plantings by square. Squares with no entry are empty. */
    val plantings: Map<Square, Planting> = emptyMap(),
    val today: LocalDate,
    val overlay: Overlay = Overlay.None,
) {
    /** The square the open sheet or dialog is about, outlined on the grid. */
    val selectedSquare: Square?
        get() = when (overlay) {
            Overlay.None -> null
            is Overlay.Details -> overlay.square
            is Overlay.Form -> overlay.form.square
            is Overlay.Clear -> overlay.square
        }
}

/** What sits on top of the grid. Only one at a time. */
sealed interface Overlay {
    data object None : Overlay

    data class Details(val square: Square) : Overlay

    data class Form(val form: PlantingForm) : Overlay

    data class Clear(val square: Square, val removedDate: LocalDate, @StringRes val errorRes: Int? = null) : Overlay
}

/** The plant and edit form. */
data class PlantingForm(
    val square: Square,
    /** Null when planting an empty square, else the planting being edited. */
    val editingPlantingId: Long?,
    val plantedDate: LocalDate,
    val cropName: String = "",
    val variety: String = "",
    val plantCount: Int = 1,
    val cropSuggestions: List<String> = emptyList(),
    val varietySuggestions: List<String> = emptyList(),
    val isSaving: Boolean = false,
    @StringRes val errorRes: Int? = null,
) {
    val isEditing: Boolean get() = editingPlantingId != null
    val canSave: Boolean get() = cropName.isNotBlank() && !isSaving
}
