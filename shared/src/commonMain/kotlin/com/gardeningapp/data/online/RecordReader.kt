package com.gardeningapp.data.online

import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SeedPacketEntity

/** The records of one read of the database. Call [read] inside a transaction. */
internal class RecordReader(db: GardenDatabase, private val seedsId: String, private val settingsId: String) {
    private val rows = db.recordDao()

    suspend fun read(): List<Entry<RecordContents>> {
        val gardens = rows.gardens()
        val gardenUids = gardens.associate { it.id to it.uid }
        val beds = rows.beds()
        val bedGardens = beds.associate { it.id to gardenUids.getValue(it.gardenId) }
        val crops = rows.crops()
        val cropNames = crops.associate { it.id to it.name }
        val cropUids = crops.associate { it.id to it.uid }
        val packets = rows.packets()
        val saved = rows.savedReminders()
        val plantings = rows.plantings()
        val bedUids = beds.associate { it.id to it.uid }
        val kept = rows.keptLinks().associate { it.recordId to it.targetId }
        val packetUids = packets.associate { it.id to it.uid }
        val savedUids = saved.associate { it.id to it.uid }
        val plantingGardens = plantings.associate { it.id to bedGardens.getValue(it.bedId) }
        val plantingUids = plantings.associate { it.id to it.uid }

        return buildList {
            gardens.forEach {
                add(Entry(it.uid, it.uid, GardenContents(it.name, it.zipCode, it.zone, it.createdDate, it.removedDate)))
            }
            beds.forEach { add(Entry(bedGardens.getValue(it.id), it.uid, BedShape.contents(it))) }
            crops.forEach { crop ->
                add(Entry(seedsId, crop.uid, CropContents(crop.name)))
                crop.sowing?.let { add(Entry(settingsId, crop.uid, SowingContents(crop.name, it))) }
            }
            packets.forEach { add(Entry(seedsId, it.uid, packet(it, cropUids.getValue(it.cropId)))) }
            saved.forEach {
                add(Entry(settingsId, it.uid, SavedReminderContents(it.title, it.days, it.everyDays)))
            }
            plantings.forEach {
                val packetId = it.seedPacketId?.let(packetUids::get) ?: kept[it.uid]
                val planting = planting(it, bedUids.getValue(it.bedId), cropNames.getValue(it.cropId), packetId)
                add(Entry(plantingGardens.getValue(it.id), it.uid, planting))
                if (!it.isNotifying) add(Entry(settingsId, it.uid, PlantingAlertContents(isNotifying = false)))
            }
            rows.reminders().forEach {
                val savedId = it.savedReminderId?.let(savedUids::get) ?: kept[it.uid]
                val reminder = reminder(it, plantingUids.getValue(it.plantingId), savedId)
                add(Entry(plantingGardens.getValue(it.plantingId), it.uid, reminder))
                val alert = ReminderAlertContents(it.isReminding, it.daysBefore)
                if (alert != ReminderAlertContents()) add(Entry(settingsId, it.uid, alert))
            }
            rows.harvests().forEach {
                val harvest = HarvestContents(plantingUids.getValue(it.plantingId), it.date, it.details)
                add(Entry(plantingGardens.getValue(it.plantingId), it.uid, harvest))
            }
            rows.usual().forEach {
                add(Entry(settingsId, it.type.stored, UsualContents(it.isOn, it.days, it.everyDays)))
            }
        }
    }

    private fun packet(row: SeedPacketEntity, cropId: String) = PacketContents(
        cropId = cropId,
        variety = row.variety,
        year = row.year,
        amount = row.amount,
        seedCount = row.seedCount,
        source = row.source,
        notes = row.notes,
        daysToMaturityMin = row.daysToMaturityMin,
        daysToMaturityMax = row.daysToMaturityMax,
        daysToEmergeMin = row.daysToEmergeMin,
        daysToEmergeMax = row.daysToEmergeMax,
        plantingDepth = row.plantingDepth,
        spacing = row.spacing,
    )

    private fun planting(row: PlantingEntity, bedId: String, cropName: String, packetId: String?) = PlantingContents(
        bedId = bedId,
        cropName = cropName,
        variety = row.variety,
        areaLeft = row.areaLeft,
        areaTop = row.areaTop,
        areaWidth = row.areaWidth,
        areaHeight = row.areaHeight,
        sowing = row.sowing,
        plantCount = row.plantCount,
        plantedDate = row.plantedDate,
        removedDate = row.removedDate,
        notes = row.notes,
        isCanceled = row.isCanceled,
        clearedBedName = row.clearedBedName,
        packetId = packetId,
        isPlanned = row.isPlanned,
        harvestStartedDate = row.harvestStartedDate,
        suggestedZone = row.suggestedZone,
    )

    private fun reminder(row: ReminderEntity, plantingId: String, savedReminderId: String?) = ReminderContents(
        plantingId = plantingId,
        type = row.type,
        title = row.title,
        savedReminderId = savedReminderId,
        dueDate = row.dueDate,
        isFixedDate = row.isFixedDate,
        everyDays = row.everyDays,
        untilDate = row.untilDate,
        startingDays = row.startingDays,
        source = row.source,
        firstDoneDate = row.firstDoneDate,
        lastDoneDate = row.lastDoneDate,
        isFinished = row.isFinished,
        isDismissed = row.isDismissed,
        isKept = row.isKept,
    )
}
