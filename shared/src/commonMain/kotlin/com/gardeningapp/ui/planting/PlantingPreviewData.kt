package com.gardeningapp.ui.planting

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GrowingInfo
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.data.Sowing
import kotlinx.datetime.LocalDate

/** Realistic sample data for the planting previews: garlic in the ground, peas planned. */
internal object PlantingPreviewData {
    val today: LocalDate = LocalDate(2026, 12, 5)

    val garlic: Planting = planting(0, 1, "Garlic", "Music", 9, "2026-10-20")
    val peas: Planting = planting(7, 6, "Peas", "Sugar Snap", 8, "2027-02-15")

    /** The packet [garlic] came from. */
    val garlicPacket = SeedPacket(
        id = 1,
        cropId = 1,
        cropName = "Garlic",
        variety = "Music",
        year = 2026,
        amount = SeedAmount.Some,
        seedCount = null,
        source = "Saved seed",
        notes = null,
        growing = GrowingInfo(DayRange(240, 270), DayRange(14, 21), "2 in", "6 in"),
    )

    private fun planting(
        row: Int,
        cropId: Long,
        cropName: String,
        variety: String?,
        plantCount: Int,
        plantedDate: String,
    ) = Planting(
        id = row + 1L,
        bedId = 1,
        area = BedArea.foot(row, 0),
        cropId = cropId,
        cropName = cropName,
        variety = variety,
        sowing = Sowing.Planted,
        plantCount = plantCount,
        plantedDate = LocalDate.parse(plantedDate),
        removedDate = null,
        notes = null,
        isCanceled = false,
        seedPacketId = null,
        isPlanned = LocalDate.parse(plantedDate) > today,
    )
}
