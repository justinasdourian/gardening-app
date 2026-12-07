package com.gardeningapp.ui.history

import com.gardeningapp.data.HistoryEntry

data class HistoryDetailsUiState(
    /** False until the planting has been read. */
    val isLoaded: Boolean = false,
    /** Null once loaded only if the planting no longer exists. */
    val entry: HistoryEntry? = null,
)
