package com.gardeningapp.ui.planting

import androidx.annotation.StringRes
import java.time.LocalDate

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
