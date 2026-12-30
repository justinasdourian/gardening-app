package com.gardeningapp.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.gardeningapp.data.dao.PlantingWithBedName
import com.gardeningapp.data.dao.PlantingWithCropName
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.PlantingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * The UI's only entry point for garden data. Cleans and validates input; the database
 * enforces the same key rules as a backstop.
 *
 * Invalid input throws [IllegalArgumentException]. An area that overlaps an active planting
 * throws [AreaOverlapException]. Every bed write runs in one transaction that re-reads the active beds, so the
 * size, 20-bed and overlap limits hold even when two edits race. Those limits and bed names count one garden.
 */
class GardenRepository(
    private val db: GardenDatabase,
    private val preferences: DataStore<Preferences>,
    val crops: CropRepository = CropRepository(db),
) {
    /** Her gardens: which one is open, and adding, removing and moving between them. */
    val gardens = GardenList(db, preferences)

    private val beds = db.bedDao()
    private val plantings = db.plantingDao()
    private val plantingReminders = PlantingReminders(db)
    private val clearing = PlantingClearing(db)

    /** Takes back what an action here did. */
    val undos = UndoRepository(db)

    /** The harvest log. */
    val harvests = HarvestRepository(db)

    /** Whether the first-launch welcome has been decided for this install. Auto Backup restores it with the file. */
    val hasSeenWelcome: Flow<Boolean> = preferences.data.map { it[HAS_SEEN_WELCOME] ?: false }

    suspend fun markWelcomeSeen() {
        preferences.edit { it[HAS_SEEN_WELCOME] = true }
    }

    /** Whether the one-time tip about pressing and holding open ground to add a bed has been shown. */
    val hasSeenAddBedTip: Flow<Boolean> = preferences.data.map { it[HAS_SEEN_ADD_BED_TIP] ?: false }

    suspend fun markAddBedTipSeen() {
        preferences.edit { it[HAS_SEEN_ADD_BED_TIP] = true }
    }

    /** The open garden's active beds, updated live. Archived beds are not on the map. */
    fun observeYard(): Flow<List<Bed>> = combine(gardens.openGarden, beds.observeActive()) { garden, rows ->
        rows.filter { it.gardenId == garden?.id }.map { it.toModel() }
    }.distinctUntilChanged()

    /** The active beds of every garden, updated live, for what covers them all, such as To do. */
    fun observeAllBeds(): Flow<List<Bed>> = beds.observeActive().map { rows -> rows.map { it.toModel() } }

    /** Active plantings in every garden's active beds, in one query, updated live. */
    fun observeAllPlantings(): Flow<List<Planting>> =
        plantings.observeActiveInAllBeds().map { rows -> rows.map { it.toModel() } }

    /**
     * Adds a bed of [rowCount] by [columnCount] feet, 1 to 10 each, to the open garden. Returns its id.
     *
     * @throws BedLimitException when the garden already has [MAX_BEDS] active beds.
     * @throws BedOverlapException when the bed would sit on another active bed.
     * @throws BedNameTakenException when another active bed has the same name, ignoring case.
     */
    suspend fun addBed(name: String, rowCount: Int, columnCount: Int, placement: BedPlacement): Long = db.transaction {
        val gardenId = gardens.openOrCreate().id
        val active = beds.getActive(gardenId)
        if (active.size >= MAX_BEDS) throw BedLimitException(MAX_BEDS)
        val cleanName = cleanBedName(name)
        requireNameFree(cleanName, active, exceptBedId = null)
        val bed = BedEntity(
            name = cleanName,
            rowCount = rowCount,
            columnCount = columnCount,
            yardX = placement.yardX,
            yardY = placement.yardY,
            quarterTurns = placement.quarterTurns,
            gardenId = gardenId,
        )
        requireNoOverlap(bed.toModel(), active)
        beds.insert(bed)
    }

    /**
     * Moves and/or rotates a bed in one call.
     *
     * @throws BedOverlapException when the new spot overlaps another active bed.
     * @throws IllegalStateException when the bed is archived.
     */
    suspend fun placeBed(bedId: Long, placement: BedPlacement) = db.transaction {
        val existing = requireActiveBed(bedId)
        val moved = existing.copy(
            yardX = placement.yardX,
            yardY = placement.yardY,
            quarterTurns = placement.quarterTurns,
        )
        requireNoOverlap(moved.toModel(), beds.getActive(moved.gardenId))
        beds.update(moved)
    }

    /** @throws BedNameTakenException when another active bed has the same name, ignoring case. */
    suspend fun renameBed(bedId: Long, name: String) = db.transaction {
        val bed = requireActiveBed(bedId)
        val cleanName = cleanBedName(name)
        requireNameFree(cleanName, beds.getActive(bed.gardenId), exceptBedId = bedId)
        beds.update(bed.copy(name = cleanName))
    }

    /**
     * Removes a bed from the map: deletes it if it never had a planting, otherwise archives it on [today]
     * so its history stays.
     *
     * @throws BedNotEmptyException when any active or planned planting is still in it.
     */
    suspend fun removeBed(bedId: Long, today: LocalDate): BedRemoval = db.transaction {
        val bed = requireActiveBed(bedId)
        val occupied = plantings.getActiveInBed(bedId)
        if (occupied.isNotEmpty()) {
            throw BedNotEmptyException(occupied.map { it.id })
        }
        if (plantings.countInBed(bedId) == 0) {
            beds.delete(bed)
            BedRemoval.Deleted
        } else {
            beds.update(bed.copy(archivedDate = today))
            BedRemoval.Archived
        }
    }

    /** Whether any planting, active or cleared, was ever recorded in the bed. It decides delete versus archive. */
    suspend fun hasPlantingHistory(bedId: Long): Boolean = plantings.countInBed(bedId) > 0

    /** "Bed N" for the lowest N no bed in the open garden uses, so a removed bed's number is reused. */
    suspend fun nextDefaultBedName(): String = defaultBedName(openBeds())

    /** A spot for a new bed, as close as possible to the yard cell [near] without touching other beds. */
    suspend fun findOpenPlacement(rowCount: Int, columnCount: Int, near: YardCell): BedPlacement =
        YardGeometry.findOpenPlacement(columnCount, rowCount, near, openBeds().map { it.toModel().footprint })

    /** Active plantings in a bed, updated live. */
    fun observeActivePlantings(bedId: Long): Flow<List<Planting>> =
        plantings.observeActive(bedId).map { rows -> rows.map { it.toModel() } }

    /**
     * Every planting that has gone in the ground, growing or cleared, newest planted first, in any bed
     * (archived ones too). Planned and canceled plantings are left out. Each entry's bed name is the one saved when
     * the crop was cleared, or the bed's current name while it grows.
     */
    fun observeHistory(): Flow<List<HistoryEntry>> =
        plantings.observeHistory().map { rows -> rows.map { it.toEntry() } }

    /** One planting for its details screen, or null if it doesn't exist or was canceled. */
    fun observeHistoryEntry(plantingId: Long): Flow<HistoryEntry?> =
        plantings.observeWithBedName(plantingId).map { it?.toEntry() }

    suspend fun getPlanting(id: Long): Planting? = plantings.getWithCropName(id)?.toModel()

    /**
     * Plants a crop in [area] of a bed and remembers [sowing] for the crop. Returns the new planting's id.
     * [plantCount] is null when sown and at least 1 when planted. A [plantedDate] after [today] makes it planned.
     * Its reminders are made with it.
     *
     * @throws AreaOverlapException when [area] overlaps an active planting, a planned one included.
     * @throws IllegalArgumentException when [area] isn't inside the bed or has a side under 2 inches.
     */
    suspend fun plant(
        bedId: Long,
        area: BedArea,
        cropName: String,
        variety: String? = null,
        sowing: Sowing = Sowing.Planted,
        plantCount: Int? = 1,
        plantedDate: LocalDate,
        notes: String? = null,
        seedPacketId: Long?,
        today: LocalDate,
    ): Long = db.transaction {
        val bed = requireActiveBed(bedId)
        requireValidArea(area, bed)
        requireValidCount(sowing, plantCount)
        requireNoPlantingOverlap(area, bedId, exceptPlantingId = null)
        val crop = crops.getOrCreate(cropName)
        requirePacketMatches(seedPacketId, crop.id)
        crops.rememberSowing(crop.id, sowing)
        val planting = PlantingEntity(
            bedId = bedId,
            areaLeft = area.left,
            areaTop = area.top,
            areaWidth = area.width,
            areaHeight = area.height,
            cropId = crop.id,
            variety = crops.canonicalVariety(crop.id, variety),
            sowing = sowing,
            plantCount = plantCount,
            plantedDate = plantedDate,
            removedDate = null,
            notes = cleanNotes(notes),
            seedPacketId = seedPacketId,
            isPlanned = plantedDate > today,
        )
        val id = plantings.insert(planting)
        plantingReminders.onPlanted(planting.copy(id = id))
        id
    }

    /**
     * Moves or resizes an active or planned planting, in its bed or into another active one ([bedId]). It keeps
     * its id, dates, notes, sowing and packet.
     *
     * @throws AreaOverlapException when [area] overlaps another active planting in that bed.
     * @throws IllegalArgumentException when there is no such planting or bed, the bed is in another garden, or [area]
     * isn't inside it or has a side under 2 inches.
     * @throws IllegalStateException when the bed is archived, or the planting was cleared or canceled.
     */
    suspend fun changeArea(plantingId: Long, bedId: Long, area: BedArea) = db.transaction {
        val existing = requirePlanting(plantingId)
        check(existing.removedDate == null) { "Planting $plantingId was cleared" }
        val bed = requireActiveBed(bedId)
        require(beds.getById(existing.bedId)?.gardenId == bed.gardenId) { "Bed $bedId is in another garden" }
        requireValidArea(area, bed)
        requireNoPlantingOverlap(area, bedId, exceptPlantingId = plantingId)
        plantings.update(
            existing.copy(
                bedId = bedId,
                areaLeft = area.left,
                areaTop = area.top,
                areaWidth = area.width,
                areaHeight = area.height,
            ),
        )
    }

    /**
     * Fixes the details of an existing planting, and remembers [sowing] for its crop. Does not change its area or
     * removal. Switching to sown drops [plantCount]; switching to planted needs one. [seedPacketId] is required so a
     * caller can't drop the link by leaving it out. A changed [plantedDate] after [today] makes it planned, and any
     * other changed date puts it in the ground. Its reminders follow.
     */
    suspend fun updatePlanting(
        plantingId: Long,
        cropName: String,
        variety: String?,
        sowing: Sowing,
        plantCount: Int?,
        plantedDate: LocalDate,
        notes: String?,
        seedPacketId: Long?,
        today: LocalDate,
    ) = db.transaction {
        val existing = requirePlanting(plantingId)
        val count = if (sowing == Sowing.Sown) null else plantCount
        requireValidCount(sowing, count)
        existing.removedDate?.let { removed ->
            require(plantedDate <= removed) { "Planted date can't be after removed date" }
        }
        db.harvestDao().firstDate(plantingId)?.let { first ->
            require(plantedDate <= first) { "Planted date can't be after a harvest" }
        }
        val crop = crops.getOrCreate(cropName)
        requirePacketMatches(seedPacketId, crop.id)
        crops.rememberSowing(crop.id, sowing)
        val isDateKept = plantedDate == existing.plantedDate || existing.removedDate != null
        val isPlanned = if (isDateKept) existing.isPlanned else plantedDate > today
        val cleanVariety = crops.canonicalVariety(crop.id, variety, exceptPlantingId = plantingId)
        // A suggestion belongs to what she grows, so it goes when that changes.
        val isSameSeed = crop.id == existing.cropId && sowing == existing.sowing &&
            CropNames.key(cleanVariety.orEmpty()) == CropNames.key(existing.variety.orEmpty())
        val updated = existing.copy(
            cropId = crop.id,
            variety = cleanVariety,
            suggestedZone = existing.suggestedZone.takeIf { isSameSeed },
            sowing = sowing,
            plantCount = count,
            plantedDate = plantedDate,
            notes = cleanNotes(notes),
            seedPacketId = seedPacketId,
            isPlanned = isPlanned,
            harvestStartedDate = existing.harvestStartedDate?.takeUnless { isPlanned }?.let { maxOf(it, plantedDate) },
        )
        plantings.update(updated)
        if (existing.removedDate != null) return@transaction
        plantingReminders.onUpdated(existing, updated)
        val isNewDate = plantedDate != existing.plantedDate || existing.isPlanned != isPlanned
        val isNewPacket = seedPacketId != existing.seedPacketId
        if ((isNewDate || isNewPacket) && !isPlanned) plantingReminders.passOver(plantingId, today)
    }

    /**
     * Clears a planting: records when the crop came out and keeps the planting as history, with its [notes]
     * and the bed's name as it is now. Returns what to hand [UndoRepository.undo] to take it back.
     *
     * @throws IllegalArgumentException when the day is before planting or before a logged harvest.
     */
    suspend fun clearSquare(plantingId: Long, removedDate: LocalDate, notes: String?): GardenUndo =
        db.transaction { clearing.clear(plantingId, removedDate, notes) }

    /**
     * Cancels a planned planting: it never went in the ground, so it is cleared on its planned date and
     * flagged as canceled. Returns what to hand [UndoRepository.undo] to take it back.
     *
     * @throws IllegalStateException when the planting isn't planned (already cleared, or planted).
     */
    suspend fun cancelPlan(plantingId: Long): GardenUndo = db.transaction { clearing.cancelPlan(plantingId) }

    /**
     * Puts a cleared planting back on its ground. Returns what to hand [UndoRepository.undo] to clear it again.
     *
     * @throws AreaOverlapException when something growing or planned is on that ground.
     * @throws IllegalStateException when it isn't cleared, or its bed was removed.
     */
    suspend fun undoClear(plantingId: Long): GardenUndo = db.transaction { clearing.restore(plantingId) }

    /**
     * Saves only the notes of a planting, active or cleared.
     *
     * @throws IllegalStateException when the planting was canceled; its notes are read-only.
     */
    suspend fun updateNotes(plantingId: Long, notes: String?) = db.transaction {
        val existing = requirePlanting(plantingId)
        check(!existing.isCanceled) { "Planting $plantingId was canceled" }
        plantings.update(existing.copy(notes = cleanNotes(notes)))
    }

    private suspend fun requirePacketMatches(seedPacketId: Long?, cropId: Long) {
        if (seedPacketId == null) return
        val packet = requireNotNull(db.seedPacketDao().getById(seedPacketId)) { "No packet with id $seedPacketId" }
        require(packet.cropId == cropId) { "Packet $seedPacketId is for another crop" }
    }

    private fun requireValidCount(sowing: Sowing, plantCount: Int?) {
        when (sowing) {
            Sowing.Sown -> require(plantCount == null) { "A sown planting has no plant count" }
            Sowing.Planted -> require(plantCount != null && plantCount >= 1) { "Plant count must be at least 1" }
        }
    }

    private fun requireValidArea(area: BedArea, bed: BedEntity) {
        require(area.width >= BedArea.MIN_SIDE && area.height >= BedArea.MIN_SIDE) {
            "An area needs sides of at least ${BedArea.MIN_SIDE} units"
        }
        require(BedAreas.fits(area, BedArea.bed(bed.rowCount, bed.columnCount))) { "Area is outside bed ${bed.id}" }
    }

    /** Shared edges are fine. Planned plantings count, as they claim their ground too. */
    private suspend fun requireNoPlantingOverlap(area: BedArea, bedId: Long, exceptPlantingId: Long?) {
        val overlapping = plantings.getActiveInBed(bedId)
            .filter { it.id != exceptPlantingId && BedAreas.overlaps(it.area, area) }
        if (overlapping.isNotEmpty()) throw AreaOverlapException(overlapping.map { it.id })
    }

    private suspend fun requireActiveBed(id: Long): BedEntity {
        val bed = requireNotNull(beds.getById(id)) { "No bed with id $id" }
        check(bed.archivedDate == null) { "Bed $id is archived" }
        return bed
    }

    private suspend fun openBeds(): List<BedEntity> = gardens.open()?.let { beds.getActive(it.id) }.orEmpty()

    private fun cleanBedName(rawName: String): String =
        CropNames.clean(rawName).also { require(it.isNotEmpty()) { "Bed name can't be blank" } }

    private fun requireNameFree(name: String, active: List<BedEntity>, exceptBedId: Long?) {
        val key = CropNames.key(name)
        if (active.any { it.id != exceptBedId && CropNames.key(it.name) == key }) throw BedNameTakenException(name)
    }

    private fun requireNoOverlap(bed: Bed, active: List<BedEntity>) {
        val footprint = bed.footprint
        if (active.any { it.id != bed.id && it.toModel().footprint.overlaps(footprint) }) throw BedOverlapException()
    }

    private suspend fun requirePlanting(id: Long): PlantingEntity =
        requireNotNull(plantings.getById(id)) { "No planting with id $id" }

    companion object {
        private val HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        private val HAS_SEEN_ADD_BED_TIP = booleanPreferencesKey("has_seen_add_bed_tip")
        const val MAX_BEDS = 20

        /** Feet per side of a bed. */
        val BED_SIZE_RANGE: IntRange = BedEntity.SIZE_RANGE

        /** Longest notes, in Unicode code points, so an emoji counts as one. */
        const val MAX_NOTES_LENGTH = 5_000
    }
}

/** "Bed N" for the lowest N that none of [beds] uses. */
internal fun defaultBedName(beds: List<BedEntity>): String {
    val used = beds.map { CropNames.key(it.name) }.toSet()
    return generateSequence(1) { it + 1 }.map { "Bed $it" }.first { CropNames.key(it) !in used }
}

internal fun BedEntity.toModel() = Bed(
    id = id,
    name = name,
    rowCount = rowCount,
    columnCount = columnCount,
    placement = BedPlacement(yardX, yardY, quarterTurns),
    gardenId = gardenId,
)

internal fun PlantingWithCropName.toModel() = Planting(
    id = planting.id,
    bedId = planting.bedId,
    area = planting.area,
    cropId = planting.cropId,
    cropName = cropName,
    variety = planting.variety,
    sowing = planting.sowing,
    plantCount = planting.plantCount,
    plantedDate = planting.plantedDate,
    removedDate = planting.removedDate,
    notes = planting.notes,
    isCanceled = planting.isCanceled,
    seedPacketId = planting.seedPacketId,
    isPlanned = planting.isPlanned,
    harvestStartedDate = listOfNotNull(planting.harvestStartedDate, firstHarvestDate).minOrNull(),
    ownHarvestStartDate = planting.harvestStartedDate,
    firstHarvestDate = firstHarvestDate,
    isNotifying = planting.isNotifying,
    suggestedZone = planting.suggestedZone,
)

internal fun PlantingWithBedName.toEntry() = HistoryEntry(
    planting = PlantingWithCropName(planting, cropName, firstHarvestDate).toModel(),
    bedName = bedName,
    gardenId = gardenId,
    gardenName = gardenName,
    isGardenRemoved = isGardenRemoved,
)
