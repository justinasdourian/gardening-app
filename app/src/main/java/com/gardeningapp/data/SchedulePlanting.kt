package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity

/** A planting as [ReminderSchedule] needs it. The crop's name plays no part in the rules. */
internal fun PlantingEntity.toSchedulePlanting() = Planting(
    id = id,
    bedId = bedId,
    area = area,
    cropId = cropId,
    cropName = "",
    variety = variety,
    sowing = sowing,
    plantCount = plantCount,
    plantedDate = plantedDate,
    removedDate = removedDate,
    notes = notes,
    isCanceled = isCanceled,
    seedPacketId = seedPacketId,
    isPlanned = isPlanned,
    harvestStartedDate = harvestStartedDate,
    isNotifying = isNotifying,
)
