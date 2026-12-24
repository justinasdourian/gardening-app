package com.gardeningapp.data

import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/** Plants a whole-foot area at [row] and [column], as tapping an empty square on the map does. */
suspend fun GardenRepository.plantFoot(
    bedId: Long,
    row: Int,
    column: Int,
    cropName: String,
    variety: String? = null,
    plantCount: Int = 1,
    plantedDate: LocalDate,
    notes: String? = null,
    seedPacketId: Long? = null,
    today: LocalDate = plantedDate,
): Long = plant(
    bedId = bedId,
    area = BedArea.foot(row, column),
    cropName = cropName,
    variety = variety,
    sowing = Sowing.Planted,
    plantCount = plantCount,
    plantedDate = plantedDate,
    notes = notes,
    seedPacketId = seedPacketId,
    today = today,
)

/** Every planting that went in the ground in the whole-foot area at [row] and [column], newest first. */
suspend fun GardenRepository.historyAt(bedId: Long, row: Int, column: Int): List<Planting> = observeHistory().first()
    .map { it.planting }
    .filter { it.bedId == bedId && it.area == BedArea.foot(row, column) }
