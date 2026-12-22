package com.gardeningapp.ui.history

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Sowing
import java.time.LocalDate

/** Realistic History content for previews. */
internal object HistoryPreviewData {
    val growing = HistoryItem(
        plantingId = 1,
        cropName = "Kale",
        variety = "Lacinato",
        bedName = "Back fence",
        plantedDate = LocalDate.of(2027, 8, 20),
        removedDate = null,
        daysInGround = 45,
        notesPreview = "Cabbage worms on the lower leaves in mid September.",
        sowing = Sowing.Planted,
    )

    private val cleared = HistoryItem(
        plantingId = 2,
        cropName = "Garlic",
        variety = "Music",
        bedName = "Bed 1",
        plantedDate = LocalDate.of(2026, 12, 10),
        removedDate = LocalDate.of(2027, 7, 2),
        daysInGround = 204,
        notesPreview = null,
        sowing = Sowing.Planted,
    )

    val entry = HistoryEntry(
        planting = Planting(
            id = 3,
            bedId = 1,
            area = BedArea.foot(0, 0),
            cropId = 6,
            cropName = "Tomato",
            variety = "Cherokee Purple",
            sowing = Sowing.Planted,
            plantCount = 1,
            plantedDate = LocalDate.of(2027, 5, 3),
            removedDate = LocalDate.of(2027, 9, 18),
            notes = "Huge crop until blight hit in late August.\n\nGrow again, but give it more air.",
            isCanceled = false,
            seedPacketId = null,
        ),
        bedName = "Back fence",
    )

    val state = HistoryUiState(
        isLoaded = true,
        hasHistory = true,
        years = listOf(HistoryYear(2027, listOf(growing)), HistoryYear(2026, listOf(cleared))),
    )
}
