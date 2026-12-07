package com.gardeningapp.ui.history

import java.time.LocalDate

/** Realistic History content for previews. */
internal object HistoryPreviewData {
    val growing = HistoryItem(
        plantingId = 1,
        cropId = 2,
        cropName = "Kale",
        variety = "Lacinato",
        bedName = "Back fence",
        plantedDate = LocalDate.of(2027, 8, 20),
        removedDate = null,
        daysInGround = 45,
        notesPreview = "Cabbage worms on the lower leaves in mid September.",
    )

    private val cleared = HistoryItem(
        plantingId = 2,
        cropId = 1,
        cropName = "Garlic",
        variety = "Music",
        bedName = "Bed 1",
        plantedDate = LocalDate.of(2026, 12, 10),
        removedDate = LocalDate.of(2027, 7, 2),
        daysInGround = 204,
        notesPreview = null,
    )

    val state = HistoryUiState(
        isLoaded = true,
        hasHistory = true,
        years = listOf(HistoryYear(2027, listOf(growing)), HistoryYear(2026, listOf(cleared))),
    )
}
