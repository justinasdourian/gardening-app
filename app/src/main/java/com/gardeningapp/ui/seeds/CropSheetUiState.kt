package com.gardeningapp.ui.seeds

import com.gardeningapp.data.CropDetails

/** The crop sheet. [details] is null until the first read, and again if the crop is gone. */
data class CropSheetUiState(
    val details: CropDetails? = null,
    /** True once the crop has been read, so a missing crop can tell the sheet to close. */
    val isLoaded: Boolean = false,
    /** Every crop's name, so renaming onto another crop's can be refused as you type. */
    val cropNames: List<String> = emptyList(),
) {
    val isGone: Boolean get() = isLoaded && details == null
}
