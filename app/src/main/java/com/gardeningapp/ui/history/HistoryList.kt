package com.gardeningapp.ui.history

import com.gardeningapp.data.CropNames
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.ui.planting.daysBetween
import java.time.LocalDate

/**
 * [entries] as History lists them: those whose crop or variety contains [query], ignoring case and extra
 * spaces, under the year they were planted. Keeps the order of [entries], which is newest planted first.
 */
fun historyYears(entries: List<HistoryEntry>, query: String, today: LocalDate): List<HistoryYear> {
    val key = CropNames.key(query)
    return entries
        .filter { it.matches(key) }
        .map { it.toRow(today) }
        .groupBy { it.plantedDate.year }
        .map { (year, rows) -> HistoryYear(year, rows) }
}

private fun HistoryEntry.matches(key: String): Boolean =
    key in CropNames.key(planting.cropName) || planting.variety?.let { key in CropNames.key(it) } == true

private fun HistoryEntry.toRow(today: LocalDate) = HistoryRow(
    plantingId = planting.id,
    cropId = planting.cropId,
    cropName = planting.cropName,
    variety = planting.variety,
    bedName = bedName,
    plantedDate = planting.plantedDate,
    removedDate = planting.removedDate,
    daysInGround = daysBetween(planting.plantedDate, planting.removedDate ?: today),
    notesPreview = planting.notes?.lineSequence()?.firstOrNull { it.isNotBlank() }?.trim(),
)
