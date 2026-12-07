package com.gardeningapp.ui.history

import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.Planting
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

    val entry = HistoryEntry(
        planting = Planting(
            id = 3,
            bedId = 1,
            row = 0,
            column = 0,
            cropId = 6,
            cropName = "Tomato",
            variety = "Cherokee Purple",
            plantCount = 1,
            plantedDate = LocalDate.of(2027, 5, 3),
            removedDate = LocalDate.of(2027, 9, 18),
            notes = "Huge crop until blight hit in late August.\n\nGrow again, but give it more air.",
            isCanceled = false,
        ),
        bedName = "Back fence",
    )

    val state = HistoryUiState(
        isLoaded = true,
        hasHistory = true,
        today = LocalDate.of(2027, 10, 4),
        years = listOf(HistoryYear(2027, listOf(growing)), HistoryYear(2026, listOf(cleared))),
    )
}
