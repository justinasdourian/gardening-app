package com.gardeningapp.ui.history

import com.gardeningapp.data.HistoryEntry
import java.time.LocalDate

data class HistoryDetailsUiState(
    /** The date a growing planting's days run to. */
    val today: LocalDate,
    /** False until the planting has been read. */
    val isLoaded: Boolean = false,
    /** Null once loaded only if the planting no longer exists. */
    val entry: HistoryEntry? = null,
)
