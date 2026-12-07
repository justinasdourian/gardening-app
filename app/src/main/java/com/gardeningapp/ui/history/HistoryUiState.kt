package com.gardeningapp.ui.history

data class HistoryUiState(
    /** False until the first read of the database finishes, so a full History never flashes as empty. */
    val isLoaded: Boolean = false,
    /** What is typed in the search field. */
    val query: String = "",
    /** Whether anything has gone in the ground yet, whatever the search says. */
    val hasHistory: Boolean = false,
    /** The plantings that match [query]. Empty with [hasHistory] true means the search matched nothing. */
    val years: List<HistoryYear> = emptyList(),
)
