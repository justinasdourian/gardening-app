package com.gardeningapp.ui.bed

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.Planting
import java.time.LocalDate

/** Realistic sample data for previews: a fall bed with garlic, greens and planned peas. */
internal object BedPreviewData {
    val today: LocalDate = LocalDate.of(2026, 12, 5)
    val bed = Bed(id = 1, name = "Bed 1", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))

    val plantings: Map<Square, Planting> = buildList {
        (0..3).forEach { column -> add(planting(0, column, 1, "Garlic", "Music", 9, "2026-10-20")) }
        add(planting(2, 0, 2, "Kale", "Lacinato", 1, "2026-09-01"))
        add(planting(2, 2, 3, "Spinach", "Bloomsdale", 9, "2026-10-05"))
        add(planting(3, 2, 4, "Lettuce", "Buttercrunch", 4, "2026-10-12"))
        add(planting(4, 0, 5, "Carrot", null, 16, "2026-09-15"))
        add(planting(7, 0, 6, "Peas", "Sugar Snap", 8, "2027-02-15"))
    }.associateBy { it.square }

    val garlic: Planting = plantings.getValue(Square(0, 0))
    val peas: Planting = plantings.getValue(Square(7, 0))

    private fun planting(
        row: Int,
        column: Int,
        cropId: Long,
        cropName: String,
        variety: String?,
        plantCount: Int,
        plantedDate: String,
    ) = Planting(
        id = row * 10L + column,
        bedId = 1,
        row = row,
        column = column,
        cropId = cropId,
        cropName = cropName,
        variety = variety,
        plantCount = plantCount,
        plantedDate = LocalDate.parse(plantedDate),
        removedDate = null,
    )
}
