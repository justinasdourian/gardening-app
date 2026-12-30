package com.gardeningapp.ui.history

import com.gardeningapp.ui.components.GardenOption

data class HistoryUiState(
    /** False until the first read of the database finishes, so a full History never flashes as empty. */
    val isLoaded: Boolean = false,
    /** What is typed in the search field. */
    val query: String = "",
    /** Whether anything has gone in the ground yet, whatever the search says. */
    val hasHistory: Boolean = false,
    /** The plantings that match [query]. Empty with [hasHistory] true means the search matched nothing. */
    val years: List<HistoryYear> = emptyList(),
    /** Her gardens, then the removed ones History still has plantings from. */
    val gardens: List<GardenOption> = emptyList(),
    /** The one garden she is looking at, or null for all of them. */
    val gardenFilter: Long? = null,
) {
    val filteredGarden: GardenOption? get() = gardens.firstOrNull { it.id == gardenFilter }
}
