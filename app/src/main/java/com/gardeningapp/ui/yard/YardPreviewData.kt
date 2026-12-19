package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Sowing
import java.time.LocalDate

/** Realistic sample data for previews: a garlic bed, a turned herb bed and an empty one. */
internal object YardPreviewData {
    val today: LocalDate = LocalDate.of(2026, 12, 5)

    val beds = listOf(
        Bed(id = 1, name = "Garlic bed", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0)),
        Bed(id = 2, name = "Herbs", rowCount = 6, columnCount = 2, placement = BedPlacement(6, 0, quarterTurns = 1)),
        Bed(id = 3, name = "Bed 3", rowCount = 3, columnCount = 3, placement = BedPlacement(6, 4)),
    )

    private val garlicBed: Map<BedArea, Planting> = buildList {
        (0..3).forEach { column -> add(planting(1, 0, column, 1, "Garlic", "Music", "2026-10-20")) }
        add(planting(1, 2, 0, 2, "Kale", "Lacinato", "2026-09-01"))
        add(planting(1, 2, 2, 3, "Spinach", "Bloomsdale", "2026-10-05"))
        add(planting(1, 7, 0, 6, "Peas", "Sugar Snap", "2027-02-15"))
    }.associateBy { it.area }

    private val herbBed: Map<BedArea, Planting> = listOf(
        planting(2, 0, 0, 4, "Parsley", "Italian", "2026-08-20"),
        planting(2, 1, 0, 5, "Thyme", null, "2026-05-01"),
    ).associateBy { it.area }

    val state = YardUiState(
        isLoaded = true,
        beds = beds,
        plantings = mapOf(1L to garlicBed, 2L to herbBed),
        today = today,
    )

    private fun planting(
        bedId: Long,
        row: Int,
        column: Int,
        cropId: Long,
        cropName: String,
        variety: String?,
        plantedDate: String,
    ) = Planting(
        id = bedId * 100 + row * 10L + column,
        bedId = bedId,
        area = BedArea.foot(row, column),
        cropId = cropId,
        cropName = cropName,
        variety = variety,
        sowing = Sowing.Planted,
        plantCount = 1,
        plantedDate = LocalDate.parse(plantedDate),
        removedDate = null,
        notes = null,
        isCanceled = false,
        seedPacketId = null,
    )
}
