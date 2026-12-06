package com.gardeningapp.ui.yard

import androidx.annotation.StringRes
import com.gardeningapp.data.GardenRepository

/** The add-bed sheet. [width] counts columns and [length] counts rows, in feet. */
data class AddBedForm(
    val name: String,
    val width: Int = DEFAULT_WIDTH,
    val length: Int = DEFAULT_LENGTH,
    val isSaving: Boolean = false,
    @StringRes val errorRes: Int? = null,
) {
    val squareCount: Int get() = width * length
    val canAdd: Boolean get() = name.isNotBlank() && !isSaving

    /** The same size with [width] and [length] kept inside the allowed range. */
    fun withSize(width: Int, length: Int): AddBedForm = copy(
        width = width.coerceIn(GardenRepository.BED_SIZE_RANGE),
        length = length.coerceIn(GardenRepository.BED_SIZE_RANGE),
    )

    companion object {
        /** Longest bed name, so it still reads on a tag above a small bed. */
        const val MAX_NAME_LENGTH = 30
        private const val DEFAULT_WIDTH = 4
        private const val DEFAULT_LENGTH = 8
    }
}
