package com.gardeningapp.data.online

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.CropNames
import com.gardeningapp.data.GardenList
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.data.YardRect
import com.gardeningapp.data.codePointLength
import kotlinx.datetime.LocalDate

/**
 * Makes the picked records a garden the app could have made: everything has its parent, names that must differ do,
 * and nothing sits on anything else. The account's records stay put and the phone's give way.
 */
internal class MergeRules(private val picked: Picked) {
    private val leftOut = mutableListOf<LeftOutPlanting>()

    fun apply(): List<LeftOutPlanting> {
        // Restoring first, so a crop brought back is combined with one of the same name.
        restoreCrops()
        combineCrops()
        settleRemovedGardens()
        requireGardens()
        // A bed put back where the account has it may be on a garden that was removed.
        settleRemovedGardens()
        renameGardens()
        placeBeds()
        placePlantings()
        hideNothing()
        followParents()
        return leftOut
    }

    private fun settleRemovedGardens() {
        returnToAccount()
        reviveGardens()
        emptyRemovedGardens()
        reviveGardens()
        requireBeds()
        reviveGardens()
    }

    /**
     * A planting this phone moved into a bed that goes with its garden returns to where the account has it, so that
     * dropping or emptying the bed can't take it along. If only this phone ended it, it stays ended there.
     */
    private fun returnToAccount() {
        for (planting in picked.all(RecordKind.Planting)) {
            val mine = planting.contents<PlantingContents>()
            val bed = picked[RecordKind.Bed, mine.bedId] ?: continue
            val garden = bed.entry.collectionId
            if (picked[RecordKind.Garden, garden] != null && !isRemoved(garden)) continue
            val online = picked.online(RecordKind.Planting, planting.entry.id) ?: continue
            val accounts = online.contents<PlantingContents>()
            val theirs = picked.online(RecordKind.Bed, accounts.bedId) ?: continue
            if (theirs.entry.id == bed.entry.id) continue
            picked.put(online)
            val isEndedHere = accounts.removedDate == null && mine.removedDate != null
            if (isEndedHere) {
                val ended = accounts.copy(removedDate = mine.removedDate, isCanceled = mine.isCanceled)
                picked.put(online.entry.copy(contents = ended))
            }
            val here = picked[RecordKind.Bed, theirs.entry.id]
            val isHidden = here?.contents<BedContents>()?.archivedDate != null
            if (here == null || (isHidden && accounts.removedDate == null && !isEndedHere)) picked.put(theirs)
        }
    }

    /** Crops with the same name become one, and packets move to the one kept. */
    private fun combineCrops() {
        val crops = picked.all(RecordKind.Crop).sortedBy { it.isPhone }
        val kept = mutableMapOf<String, String>()
        val replaced = mutableMapOf<String, String>()
        for (crop in crops) {
            val key = CropNames.key(crop.contents<CropContents>().name)
            val first = kept.getOrPut(key) { crop.entry.id }
            if (first != crop.entry.id) {
                replaced[crop.entry.id] = first
                picked.remove(crop.entry)
                picked[RecordKind.Sowing, crop.entry.id]?.let { picked.remove(it.entry) }
            }
        }
        for (packet in picked.all(RecordKind.Packet)) {
            val contents = packet.contents<PacketContents>()
            val cropId = replaced[contents.cropId] ?: continue
            picked.put(packet.entry.copy(contents = contents.copy(cropId = cropId)))
        }
    }

    private fun restoreCrops() {
        for (packet in picked.all(RecordKind.Packet)) {
            val cropId = packet.contents<PacketContents>().cropId
            if (picked[RecordKind.Crop, cropId] == null) picked.either(RecordKind.Crop, cropId)?.let(picked::put)
        }
    }

    /**
     * A garden removed on the phone comes back when the account has a bed on its map that is kept, since the account
     * wins when both sides changed. Otherwise the bed would be on no map.
     */
    private fun reviveGardens() {
        for (bed in picked.all(RecordKind.Bed)) {
            val gardenId = bed.entry.collectionId
            val online = picked.online(RecordKind.Bed, bed.entry.id) ?: continue
            val isActiveThere = online.entry.collectionId == gardenId &&
                online.contents<BedContents>().archivedDate == null &&
                bed.contents<BedContents>().archivedDate == null
            val accounts = picked.online(RecordKind.Garden, gardenId)?.contents<GardenContents>()
            if (!isActiveThere || !isRemoved(gardenId) || accounts == null || accounts.removedDate != null) continue
            val garden = requireNotNull(picked[RecordKind.Garden, gardenId]) { "A removed garden is picked" }
            picked.put(garden.entry.copy(contents = garden.contents<GardenContents>().copy(removedDate = null)))
        }
    }

    /**
     * A bed still on the map of a garden that was removed goes where the account has it. A bed only this phone has
     * gets what removing the garden does: it is archived with its crops cleared and its plans canceled, or left out
     * when nothing was ever planted in it.
     */
    private fun emptyRemovedGardens() {
        for (bed in picked.all(RecordKind.Bed)) {
            val contents = bed.contents<BedContents>()
            if (contents.archivedDate != null || !isRemoved(bed.entry.collectionId)) continue
            // One only the phone removed is revived next.
            val online = picked.online(RecordKind.Bed, bed.entry.id)
                ?.takeUnless { isRemovedOnline(it.entry.collectionId) }
            val plantings = plantingsIn(bed.entry.id)
            val removed = requireNotNull(picked[RecordKind.Garden, bed.entry.collectionId])
                .contents<GardenContents>().removedDate
            if (online != null) {
                picked.put(online)
            } else if (plantings.isEmpty() || removed == null) {
                picked.remove(bed.entry)
            } else {
                picked.put(bed.entry.copy(contents = contents.copy(archivedDate = removed)))
                plantings.forEach { clear(it, removed) }
            }
        }
    }

    private fun isRemovedOnline(gardenId: String): Boolean =
        picked.online(RecordKind.Garden, gardenId)?.contents<GardenContents>()?.removedDate != null

    private fun plantingsIn(bedId: String): List<Candidate> =
        picked.all(RecordKind.Planting).filter { it.contents<PlantingContents>().bedId == bedId }

    /**
     * Ends a planting still active, as of the day its bed or garden was removed, or of its own last date if that is
     * later. One still planned is canceled.
     */
    private fun clear(planting: Candidate, removed: LocalDate) {
        val contents = planting.contents<PlantingContents>()
        if (contents.removedDate != null) return
        val harvested = picked.all(RecordKind.Harvest)
            .map { it.contents<HarvestContents>() }
            .filter { it.plantingId == planting.entry.id }
            .map { it.date }
        val last = (harvested + contents.plantedDate + removed).max()
        val ended = if (contents.isPlanned) {
            contents.copy(removedDate = contents.plantedDate, isCanceled = true)
        } else {
            contents.copy(removedDate = last)
        }
        picked.put(planting.entry.copy(contents = ended))
    }

    private fun isRemoved(gardenId: String): Boolean =
        picked[RecordKind.Garden, gardenId]?.contents<GardenContents>()?.removedDate != null

    /**
     * A planting whose bed only the phone removed takes the account's version with its bed. In a bed the account
     * archived, it is ended as removing the bed would. One whose bed the account deleted is left out.
     */
    private fun requireBeds() {
        for (planting in picked.all(RecordKind.Planting)) {
            val bedId = planting.contents<PlantingContents>().bedId
            val bed = picked[RecordKind.Bed, bedId]
            if (hasBed(planting.contents(), bed)) continue
            val online = picked.online(RecordKind.Planting, planting.entry.id)
            val theirs = online?.let { picked.online(RecordKind.Bed, it.contents<PlantingContents>().bedId) }
            if (online != null && theirs != null && hasBed(online.contents(), theirs)) {
                picked.put(online)
                picked.put(theirs)
            } else if (bed != null) {
                clear(planting, requireNotNull(bed.contents<BedContents>().archivedDate))
            } else if (!archiveBedFor(planting.contents())) {
                leaveOut(planting)
            }
        }
    }

    /** A cleared planting keeps its history in a bed the phone removed and the account still has. */
    private fun archiveBedFor(planting: PlantingContents): Boolean {
        val cleared = planting.removedDate ?: return false
        val bed = picked.online(RecordKind.Bed, planting.bedId) ?: return false
        picked.put(bed.entry.copy(contents = bed.contents<BedContents>().copy(archivedDate = cleared)))
        return true
    }

    private fun hasBed(planting: PlantingContents, bed: Candidate?): Boolean =
        bed != null && (planting.removedDate != null || bed.contents<BedContents>().archivedDate == null)

    /**
     * A garden comes back only when the account still has it and only this phone removed it. Otherwise it is deleted,
     * and a bed in it goes back where the account has it, or goes too when the account has no garden for it.
     */
    private fun requireGardens() {
        for (bed in picked.all(RecordKind.Bed)) {
            val gardenId = bed.entry.collectionId
            if (picked[RecordKind.Garden, gardenId] != null) continue
            val online = picked.online(RecordKind.Garden, gardenId)
            val theirs = picked.online(RecordKind.Bed, bed.entry.id)
            val theirGarden = theirs?.let { picked.online(RecordKind.Garden, it.entry.collectionId) }
            if (online != null) {
                picked.put(online)
            } else if (theirs != null && theirGarden != null) {
                picked.put(theirs)
                if (picked[RecordKind.Garden, theirs.entry.collectionId] == null) picked.put(theirGarden)
            } else {
                plantingsIn(bed.entry.id).forEach(::leaveOut)
                picked.remove(bed.entry)
            }
        }
    }

    /** Two gardens can't share a name, so the phone's becomes "My garden 2". */
    private fun renameGardens() {
        val active = picked.all(RecordKind.Garden)
            .filter { it.contents<GardenContents>().removedDate == null }
            .sortedBy { it.isPhone }
        val taken = mutableSetOf<String>()
        for (garden in active) {
            val contents = garden.contents<GardenContents>()
            var name = contents.name
            var number = 2
            while (!taken.add(CropNames.key(name))) name = numbered(contents.name, number++)
            if (name != contents.name) picked.put(garden.entry.copy(contents = contents.copy(name = name)))
        }
    }

    private fun numbered(name: String, number: Int): String {
        var base = name
        while ("$base $number".codePointLength() > GardenList.MAX_NAME_LENGTH) base = base.dropLast(1).trimEnd()
        return "$base $number"
    }

    /** A phone's bed whose ground is taken moves to open ground, and one whose name is takes a "Bed N" one. */
    private fun placeBeds() {
        val gardens = picked.all(RecordKind.Bed)
            .filter { it.contents<BedContents>().archivedDate == null }
            .groupBy { it.entry.collectionId }
        for (beds in gardens.values) {
            val names = mutableSetOf<String>()
            val ground = mutableListOf<YardRect>()
            for (bed in beds.sortedBy { it.isPhone }) {
                val contents = bed.contents<BedContents>()
                var name = contents.name
                var number = 1
                while (!names.add(CropNames.key(name))) name = "Bed ${number++}"
                var placed = contents.copy(name = name)
                var footprint = footprint(placed)
                if (bed.isPhone && ground.any { it.overlaps(footprint) }) {
                    val spot = YardGeometry.findOpenPlacement(footprint.width, footprint.height, middle(ground), ground)
                    placed = BedShape.moved(placed, spot.copy(quarterTurns = BedShape.placement(placed).quarterTurns))
                    footprint = footprint(placed)
                }
                ground += footprint
                if (placed != contents) picked.put(bed.entry.copy(contents = placed))
            }
        }
    }

    private fun footprint(bed: BedContents): YardRect =
        YardGeometry.footprint(BedShape.rowCount(bed), BedShape.columnCount(bed), BedShape.placement(bed))

    private fun middle(rects: List<YardRect>) = YardCell(
        (rects.minOf { it.left } + rects.maxOf { it.right }) / 2,
        (rects.minOf { it.top } + rects.maxOf { it.bottom }) / 2,
    )

    /**
     * A phone's planting whose spot is taken goes back to the account's version, in whichever bed that is. That can
     * take the spot of another of the phone's, so it repeats until nothing moves. Only a planting the account has never
     * had is left out.
     */
    private fun placePlantings() {
        while (true) {
            val blocked = blockedPlantings()
            val back = blocked.mapNotNull { picked.online(RecordKind.Planting, it.entry.id) }
            if (back.isEmpty()) {
                blocked.forEach(::leaveOut)
                return
            }
            back.forEach(::takeBack)
        }
    }

    /** The phone's plantings in the ground that don't fit beside the account's and the phone's before them. */
    private fun blockedPlantings(): List<Candidate> = picked.all(RecordKind.Planting)
        .filter { it.contents<PlantingContents>().removedDate == null }
        .groupBy { it.contents<PlantingContents>().bedId }
        .flatMap { (bedId, plantings) ->
            val bed = picked[RecordKind.Bed, bedId]?.contents<BedContents>() ?: return@flatMap emptyList()
            val ground = BedArea.bed(BedShape.rowCount(bed), BedShape.columnCount(bed))
            val taken = mutableListOf<BedArea>()
            plantings.sortedBy { it.isPhone }.filter { planting ->
                val area = area(planting.contents())
                val fits = BedAreas.fits(area, ground) && taken.none { BedAreas.overlaps(it, area) }
                if (!planting.isPhone || fits) taken += area
                planting.isPhone && !fits
            }
        }

    private fun takeBack(online: Candidate) {
        picked.put(online)
        if (online.contents<PlantingContents>().removedDate != null) return
        val bedId = online.contents<PlantingContents>().bedId
        val here = picked[RecordKind.Bed, bedId]
        val isHidden = here == null || here.contents<BedContents>().archivedDate != null
        val bed = if (isHidden) picked.online(RecordKind.Bed, bedId) else here
        if (bed == null) return
        picked.put(bed)
        val gardenId = bed.entry.collectionId
        if (picked[RecordKind.Garden, gardenId] == null || isRemoved(gardenId)) {
            picked.online(RecordKind.Garden, gardenId)?.let(picked::put)
        }
        placeBeds()
    }

    /** The last check: nothing still growing may be in a bed or garden that isn't on a map. */
    private fun hideNothing() {
        for (planting in picked.all(RecordKind.Planting)) {
            val contents = planting.contents<PlantingContents>()
            if (contents.removedDate != null) continue
            val bed = picked[RecordKind.Bed, contents.bedId]
            val archived = bed?.contents<BedContents>()?.archivedDate
            val removed = bed?.let { picked[RecordKind.Garden, it.entry.collectionId] }
                ?.contents<GardenContents>()?.removedDate
            val ended = archived ?: removed
            when {
                bed == null || picked[RecordKind.Garden, bed.entry.collectionId] == null -> leaveOut(planting)
                ended != null -> clear(planting, ended)
            }
        }
    }

    private fun area(planting: PlantingContents) =
        BedArea(planting.areaLeft, planting.areaTop, planting.areaWidth, planting.areaHeight)

    private fun leaveOut(planting: Candidate) {
        val contents = planting.contents<PlantingContents>()
        val bed = picked[RecordKind.Bed, contents.bedId] ?: picked.either(RecordKind.Bed, contents.bedId)
        picked.remove(planting.entry)
        // She is told only of what she added herself and would otherwise never see again.
        if (picked.wasOnline(RecordKind.Planting, planting.entry.id)) return
        val bedName = bed?.contents<BedContents>()?.name.orEmpty()
        leftOut += LeftOutPlanting(
            cropName = contents.cropName,
            variety = contents.variety,
            bedName = bedName,
            plantedDate = contents.plantedDate,
            isSown = contents.sowing == Sowing.Sown,
        )
    }

    /** Puts each record in its parent's garden, and drops those whose parent is gone. */
    private fun followParents() {
        for (planting in picked.all(RecordKind.Planting)) {
            follow(planting, RecordKind.Bed, planting.contents<PlantingContents>().bedId)
        }
        val types = mutableSetOf<Pair<String, ReminderType>>()
        for (reminder in picked.all(RecordKind.Reminder).sortedBy { it.isPhone }) {
            val contents = reminder.contents<ReminderContents>()
            // A planting has at most one of each built-in type, and each side may have added one.
            if (contents.type != ReminderType.Custom && !types.add(contents.plantingId to contents.type)) {
                picked.remove(reminder.entry)
            } else {
                follow(reminder, RecordKind.Planting, contents.plantingId)
            }
        }
        for (harvest in picked.all(RecordKind.Harvest)) {
            follow(harvest, RecordKind.Planting, harvest.contents<HarvestContents>().plantingId)
        }
        dropAlone(RecordKind.PlantingAlert, RecordKind.Planting)
        dropAlone(RecordKind.ReminderAlert, RecordKind.Reminder)
        dropAlone(RecordKind.Sowing, RecordKind.Crop)
    }

    private fun follow(child: Candidate, parentKind: RecordKind, parentId: String) {
        val parent = picked[parentKind, parentId]
        if (parent == null) {
            picked.remove(child.entry)
        } else {
            picked.put(child.entry.copy(collectionId = parent.entry.collectionId))
        }
    }

    /** A settings record that is about one row goes with it. */
    private fun dropAlone(kind: RecordKind, aboutKind: RecordKind) {
        for (record in picked.all(kind)) {
            if (picked[aboutKind, record.entry.id] == null) picked.remove(record.entry)
        }
    }

    private inline fun <reified T : RecordContents> Candidate.contents(): T = entry.contents as T
}
