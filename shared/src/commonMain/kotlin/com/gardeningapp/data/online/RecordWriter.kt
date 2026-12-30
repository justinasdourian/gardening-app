package com.gardeningapp.data.online

import com.gardeningapp.data.CropNames
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.GardenEntity
import com.gardeningapp.data.entity.HarvestEntity
import com.gardeningapp.data.entity.KeptLinkEntity
import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import com.gardeningapp.data.entity.SeedPacketEntity
import com.gardeningapp.data.entity.UsualReminderEntity
import com.gardeningapp.data.newUid
import kotlinx.datetime.LocalDate

/**
 * Makes the database hold exactly the records given, matching rows by permanent ID. Call [write] inside a
 * transaction. It goes parents first, and deletes what is gone once nothing points at it.
 */
internal class RecordWriter(db: GardenDatabase, private val today: LocalDate) {
    private val rows = db.recordDao()
    private val links = mutableListOf<KeptLinkEntity>()

    suspend fun write(entries: List<Entry<RecordContents>>) {
        val plantings = entries.of<PlantingContents>()
        val reminders = entries.of<ReminderContents>()
        val harvests = entries.of<HarvestContents>()
        deleteGoneChildren(plantings.ids(), reminders.ids(), harvests.ids())

        val gardenIds = writeGardens(entries.of())
        val bedIds = writeBeds(entries.of(), gardenIds)
        val crops = writeCrops(entries.of(), entries.of(), plantings.map { it.contents.cropName })
        val packets = writePackets(entries.of(), crops)
        val savedIds = writeSavedReminders(entries.of())
        val plantingIds = writePlantings(plantings, entries.of(), bedIds, crops, packets)
        writeReminders(reminders, entries.of(), plantingIds, savedIds)
        writeHarvests(harvests, plantingIds)

        deleteGoneParents(entries, crops)
        writeUsual(entries.of())
        rows.deleteKeptLinks()
        links.forEach { rows.insert(it) }
    }

    private suspend fun deleteGoneChildren(plantings: Set<String>, reminders: Set<String>, harvests: Set<String>) {
        rows.harvests().filter { it.uid !in harvests }.forEach { rows.delete(it) }
        rows.reminders().filter { it.uid !in reminders }.forEach { rows.delete(it) }
        rows.plantings().filter { it.uid !in plantings }.forEach { rows.delete(it) }
    }

    private suspend fun writeGardens(entries: List<Entry<GardenContents>>): Map<String, Long> {
        val existing = rows.gardens().associateBy { it.uid }
        return entries.associate { (_, uid, garden) ->
            val old = existing[uid]
            val row = GardenEntity(
                id = old?.id ?: 0,
                name = garden.name,
                zipCode = garden.zipCode,
                zone = garden.zone,
                createdDate = garden.createdDate ?: old?.createdDate ?: today,
                removedDate = garden.removedDate,
                uid = uid,
            )
            uid to if (old == null) rows.insert(row) else row.id.also { rows.update(row) }
        }
    }

    private suspend fun writeBeds(entries: List<Entry<BedContents>>, gardenIds: Map<String, Long>): Map<String, Long> {
        val existing = rows.beds().associateBy { it.uid }
        return entries.associate { (collectionId, uid, bed) ->
            val placement = BedShape.placement(bed)
            val row = BedEntity(
                id = existing[uid]?.id ?: 0,
                name = bed.name,
                rowCount = BedShape.rowCount(bed),
                columnCount = BedShape.columnCount(bed),
                yardX = placement.yardX,
                yardY = placement.yardY,
                quarterTurns = placement.quarterTurns,
                archivedDate = bed.archivedDate,
                gardenId = requireNotNull(gardenIds[collectionId]) { "No garden $collectionId" },
                uid = uid,
            )
            uid to if (row.id == 0L) rows.insert(row) else row.id.also { rows.update(row) }
        }
    }

    /** The crops by permanent ID and by name key, including any a planting names that has no record. */
    private class Crops(val byUid: Map<String, Long>, val byName: Map<String, Long>)

    private suspend fun writeCrops(
        entries: List<Entry<CropContents>>,
        sowings: List<Entry<SowingContents>>,
        plantedNames: List<String>,
    ): Crops {
        val existing = rows.crops()
        // Names are unique, so each gets out of the way before any takes its new one.
        existing.forEach { rows.update(it.copy(normalizedName = "\u0000${it.id}")) }
        val sowing = sowings.associate { CropNames.key(it.contents.cropName) to it.contents.sowing }
        val byUid = mutableMapOf<String, Long>()
        val byName = mutableMapOf<String, Long>()
        val claimed = mutableSetOf<Long>()

        suspend fun save(uid: String, name: String) {
            val key = CropNames.key(name)
            val old = existing.firstOrNull { it.uid == uid && it.id !in claimed }
                ?: existing.firstOrNull { it.normalizedName == key && it.id !in claimed }
            val row = CropEntity(old?.id ?: 0, name, key, sowing[key], uid)
            val id = if (old == null) rows.insert(row) else row.id.also { rows.update(row) }
            claimed += id
            byUid[uid] = id
            byName[key] = id
        }
        entries.forEach { save(it.id, it.contents.name) }
        plantedNames.forEach { name ->
            if (CropNames.key(name) !in byName) {
                val old = existing.firstOrNull { it.normalizedName == CropNames.key(name) && it.id !in claimed }
                save(old?.uid ?: newUid(), name)
            }
        }
        return Crops(byUid, byName)
    }

    /** Each packet's number and its crop's, by permanent ID. */
    private suspend fun writePackets(
        entries: List<Entry<PacketContents>>,
        crops: Crops,
    ): Map<String, Pair<Long, Long>> {
        val existing = rows.packets().associateBy { it.uid }
        return entries.associate { (_, uid, packet) ->
            val old = existing[uid]
            val row = SeedPacketEntity(
                id = old?.id ?: 0,
                cropId = requireNotNull(crops.byUid[packet.cropId]) { "No crop ${packet.cropId}" },
                variety = packet.variety,
                year = packet.year,
                amount = packet.amount,
                seedCount = packet.seedCount,
                source = packet.source,
                notes = packet.notes,
                amountPromptedOn = old?.amountPromptedOn,
                daysToMaturityMin = packet.daysToMaturityMin,
                daysToMaturityMax = packet.daysToMaturityMax,
                daysToEmergeMin = packet.daysToEmergeMin,
                daysToEmergeMax = packet.daysToEmergeMax,
                plantingDepth = packet.plantingDepth,
                spacing = packet.spacing,
                uid = uid,
            )
            val id = if (old == null) rows.insert(row) else row.id.also { rows.update(row) }
            uid to (id to row.cropId)
        }
    }

    private suspend fun writeSavedReminders(entries: List<Entry<SavedReminderContents>>): Map<String, Long> {
        val existing = rows.savedReminders().associateBy { it.uid }
        return entries.associate { (_, uid, saved) ->
            val row = SavedReminderEntity(existing[uid]?.id ?: 0, saved.title, saved.days, saved.everyDays, uid)
            uid to if (row.id == 0L) rows.insert(row) else row.id.also { rows.update(row) }
        }
    }

    private suspend fun writePlantings(
        entries: List<Entry<PlantingContents>>,
        alerts: List<Entry<PlantingAlertContents>>,
        bedIds: Map<String, Long>,
        crops: Crops,
        packets: Map<String, Pair<Long, Long>>,
    ): Map<String, Long> {
        val existing = rows.plantings().associateBy { it.uid }
        val notifying = alerts.associate { it.id to it.contents.isNotifying }
        return entries.associate { (_, uid, planting) ->
            val cropId = requireNotNull(crops.byName[CropNames.key(planting.cropName)]) { "No crop" }
            val row = PlantingEntity(
                id = existing[uid]?.id ?: 0,
                bedId = requireNotNull(bedIds[planting.bedId]) { "No bed ${planting.bedId}" },
                areaLeft = planting.areaLeft,
                areaTop = planting.areaTop,
                areaWidth = planting.areaWidth,
                areaHeight = planting.areaHeight,
                cropId = cropId,
                variety = planting.variety,
                sowing = planting.sowing,
                plantCount = planting.plantCount,
                plantedDate = planting.plantedDate,
                removedDate = planting.removedDate,
                notes = planting.notes,
                isCanceled = planting.isCanceled,
                clearedBedName = planting.clearedBedName,
                // A packet of another crop, after one side renamed it, stays a link to sort out later.
                seedPacketId = linked(
                    uid,
                    planting.packetId,
                    packets.filterValues { it.second == cropId }.mapValues { it.value.first },
                ),
                isPlanned = planting.isPlanned,
                harvestStartedDate = planting.harvestStartedDate,
                isNotifying = notifying[uid] ?: true,
                suggestedZone = planting.suggestedZone,
                uid = uid,
            )
            uid to if (row.id == 0L) rows.insert(row) else row.id.also { rows.update(row) }
        }
    }

    private suspend fun writeReminders(
        entries: List<Entry<ReminderContents>>,
        alerts: List<Entry<ReminderAlertContents>>,
        plantingIds: Map<String, Long>,
        savedIds: Map<String, Long>,
    ) {
        val existing = rows.reminders().associateBy { it.uid }
        val alert = alerts.associate { it.id to it.contents }
        for ((_, uid, reminder) in entries) {
            val hers = alert[uid] ?: ReminderAlertContents()
            val row = ReminderEntity(
                id = existing[uid]?.id ?: 0,
                plantingId = requireNotNull(plantingIds[reminder.plantingId]) { "No planting ${reminder.plantingId}" },
                type = reminder.type,
                title = reminder.title,
                savedReminderId = linked(uid, reminder.savedReminderId, savedIds),
                dueDate = reminder.dueDate,
                isFixedDate = reminder.isFixedDate,
                everyDays = reminder.everyDays,
                untilDate = reminder.untilDate,
                startingDays = reminder.startingDays,
                source = reminder.source,
                daysBefore = hers.daysBefore,
                firstDoneDate = reminder.firstDoneDate,
                lastDoneDate = reminder.lastDoneDate,
                isFinished = reminder.isFinished,
                isDismissed = reminder.isDismissed,
                isReminding = hers.isReminding,
                isKept = reminder.isKept,
                uid = uid,
            )
            if (row.id == 0L) rows.insert(row) else rows.update(row)
        }
    }

    private suspend fun writeHarvests(entries: List<Entry<HarvestContents>>, plantingIds: Map<String, Long>) {
        val existing = rows.harvests().associateBy { it.uid }
        // New rows go in by permanent ID, which is the order she logged them.
        for ((_, uid, harvest) in entries.sortedBy { it.id }) {
            val row = HarvestEntity(
                id = existing[uid]?.id ?: 0,
                plantingId = requireNotNull(plantingIds[harvest.plantingId]) { "No planting ${harvest.plantingId}" },
                date = harvest.date,
                details = harvest.details,
                uid = uid,
            )
            if (row.id == 0L) rows.insert(row) else rows.update(row)
        }
    }

    private suspend fun deleteGoneParents(entries: List<Entry<RecordContents>>, crops: Crops) {
        val packets = entries.of<PacketContents>().ids()
        val saved = entries.of<SavedReminderContents>().ids()
        val beds = entries.of<BedContents>().ids()
        val gardens = entries.of<GardenContents>().ids()
        rows.packets().filter { it.uid !in packets }.forEach { rows.delete(it) }
        rows.savedReminders().filter { it.uid !in saved }.forEach { rows.delete(it) }
        rows.beds().filter { it.uid !in beds }.forEach { rows.delete(it) }
        rows.gardens().filter { it.uid !in gardens }.forEach { rows.delete(it) }
        val kept = crops.byUid.values.toSet()
        rows.crops().filter { it.id !in kept }.forEach { rows.delete(it) }
    }

    private suspend fun writeUsual(entries: List<Entry<UsualContents>>) {
        rows.deleteUsual()
        for ((_, id, usual) in entries) {
            val type = ReminderType.entries.firstOrNull { it.stored == id } ?: throw NewerFormatException()
            rows.insert(UsualReminderEntity(type, usual.isOn, usual.days, usual.everyDays))
        }
    }

    /** The row [targetId] names, or null after noting it down when that isn't on this phone. */
    private fun linked(recordId: String, targetId: String?, ids: Map<String, Long>): Long? {
        if (targetId == null) return null
        return ids[targetId] ?: null.also { links += KeptLinkEntity(recordId, targetId) }
    }
}

/** The entries holding a [T]. */
internal inline fun <reified T : RecordContents> List<Entry<RecordContents>>.of(): List<Entry<T>> = mapNotNull {
    val contents = it.contents as? T ?: return@mapNotNull null
    Entry(it.collectionId, it.id, contents)
}

internal fun List<Entry<RecordContents>>.ids(): Set<String> = mapTo(mutableSetOf()) { it.id }
