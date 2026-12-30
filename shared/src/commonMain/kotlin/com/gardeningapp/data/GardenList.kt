package com.gardeningapp.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.GardenEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.datetime.LocalDate

/**
 * Her gardens and the rules between them: which one is open, adding, renaming and removing them, and moving a bed.
 * The first one is made only once something needs it, so a phone with just seeds has no garden. See
 * docs/in-progress/several-gardens/tech-spec.md.
 */
class GardenList(
    private val db: GardenDatabase,
    private val preferences: DataStore<Preferences>,
    private val today: () -> LocalDate = ::currentDate,
) {
    private val gardens = db.gardenDao()
    private val beds = db.bedDao()
    private val plantings = db.plantingDao()
    private val clearing = PlantingClearing(db)
    private val openId: Flow<Long?> = preferences.data.map { it[OPEN_GARDEN] }.distinctUntilChanged()

    /** Her gardens, oldest first, updated live. */
    val all: Flow<List<Garden>> = gardens.observeActive().map { rows -> rows.map { it.toModel() } }

    /** The garden on the map, updated live, or null before anything has needed one. */
    val openGarden: Flow<Garden?> = combine(all, openId) { list, id ->
        list.firstOrNull { it.id == id }
            ?: list.firstOrNull()
    }.onStart { adoptSettingsZone() }.distinctUntilChanged()

    /** The open garden, or null before anything has needed one. */
    internal suspend fun open(): GardenEntity? {
        val active = gardens.getActive()
        val id = preferences.data.first()[OPEN_GARDEN]
        return active.firstOrNull { it.id == id } ?: active.firstOrNull()
    }

    /** The open garden, making the first one if she has none. */
    internal suspend fun openOrCreate(): GardenEntity = db.transaction {
        open() ?: GardenEntity(name = FIRST_NAME, zipCode = null, zone = null, createdDate = today())
            .let { it.copy(id = gardens.insert(it)) }
    }

    /** Shows [gardenId] on the map from now on. */
    suspend fun show(gardenId: Long) {
        requireActive(gardenId)
        preferences.edit { it[OPEN_GARDEN] = gardenId }
    }

    /** The open garden's ZIP code and zone, which a new one starts with. */
    suspend fun openZone(): Pair<String?, String?> {
        adoptSettingsZone()
        val garden = open()
        return garden?.zipCode to garden?.zone
    }

    /**
     * Adds a garden with [zipCode] and [zone], by default the open one's. Returns its id. The open garden stays open.
     *
     * @throws GardenLimitException when she has [MAX_GARDENS].
     * @throws GardenNameTakenException when another garden has the name, ignoring case.
     */
    suspend fun add(name: String, place: Pair<String?, String?>? = null): Long {
        adoptSettingsZone()
        return db.transaction {
            val current = openOrCreate()
            val active = gardens.getActive()
            if (active.size >= MAX_GARDENS) throw GardenLimitException(MAX_GARDENS)
            val cleanName = cleanName(name)
            requireNameFree(cleanName, active, exceptId = null)
            val (zipCode, zone) = place ?: (current.zipCode to current.zone)
            gardens.insert(GardenEntity(name = cleanName, zipCode = zipCode, zone = zone, createdDate = today()))
        }
    }

    /** @throws GardenNameTakenException when another garden has the name, ignoring case. */
    suspend fun rename(gardenId: Long, name: String) = db.transaction {
        val garden = requireActive(gardenId)
        val cleanName = cleanName(name)
        requireNameFree(cleanName, gardens.getActive(), exceptId = gardenId)
        gardens.update(garden.copy(name = cleanName))
    }

    /**
     * Removes a garden. Growing crops are cleared as of [today] and planned ones canceled, and History keeps them. A
     * garden where nothing was ever planted or planned is deleted with its beds, and so is everything in one removed
     * with [deletesHistory]. This can't be undone.
     *
     * @throws LastGardenException when it is her only one.
     */
    suspend fun remove(gardenId: Long, today: LocalDate, deletesHistory: Boolean = false) = db.transaction {
        val garden = requireActive(gardenId)
        if (gardens.getActive().size < 2) throw LastGardenException()
        if (deletesHistory) {
            gardens.deleteHarvestsIn(gardenId)
            gardens.deleteRemindersIn(gardenId)
            gardens.deletePlantingsIn(gardenId)
            gardens.deleteBedsIn(gardenId)
        }
        var hasHistory = false
        for (bed in beds.getAllIn(gardenId)) {
            if (plantings.countInBed(bed.id) == 0) {
                beds.delete(bed)
                continue
            }
            hasHistory = true
            if (bed.archivedDate != null) continue
            empty(bed, today)
            beds.update(bed.copy(archivedDate = today))
        }
        if (hasHistory) gardens.update(garden.copy(removedDate = today)) else gardens.delete(garden)
    }

    /**
     * Moves a bed, with its plantings and their history, onto open ground in another garden. It takes a "Bed N" name
     * if its own is taken there. Returns what [undoMove] takes.
     *
     * @throws BedLimitException when the other garden is full.
     */
    suspend fun moveBed(bedId: Long, toGardenId: Long): BedMove = db.transaction {
        val bed = requireActiveBed(bedId)
        require(bed.gardenId != toGardenId) { "Bed $bedId is already in garden $toGardenId" }
        requireActive(toGardenId)
        val there = beds.getActive(toGardenId)
        if (there.size >= GardenRepository.MAX_BEDS) throw BedLimitException(GardenRepository.MAX_BEDS)
        val isTaken = there.any { CropNames.key(it.name) == CropNames.key(bed.name) }
        val footprint = bed.toModel().footprint
        val footprints = there.map { it.toModel().footprint }
        val spot = YardGeometry.findOpenPlacement(footprint.width, footprint.height, middle(footprints), footprints)
        val newName = if (isTaken) defaultBedName(there) else bed.name
        beds.update(bed.copy(gardenId = toGardenId, name = newName, yardX = spot.yardX, yardY = spot.yardY))
        val oldPlacement = BedPlacement(bed.yardX, bed.yardY, bed.quarterTurns)
        BedMove(bedId, bed.gardenId, toGardenId, bed.name, newName, oldPlacement)
    }

    /**
     * Puts a moved bed back where it was. What she has changed since stays: its turn, and its name unless it is still
     * the one the move gave it.
     *
     * @throws IllegalStateException when it, its garden, its name or the ground there is gone. Nothing changes.
     */
    suspend fun undoMove(move: BedMove) = db.transaction {
        val bed = checkNotNull(beds.getById(move.bedId)) { "Bed ${move.bedId} was deleted" }
        check(bed.archivedDate == null) { "Bed ${move.bedId} is archived" }
        check(bed.gardenId == move.toGardenId) { "Bed ${move.bedId} has moved again" }
        val from = checkNotNull(gardens.getById(move.fromGardenId)) { "Garden ${move.fromGardenId} was deleted" }
        check(from.removedDate == null) { "Garden ${move.fromGardenId} was removed" }
        val there = beds.getActive(move.fromGardenId)
        check(there.size < GardenRepository.MAX_BEDS) { "Garden ${move.fromGardenId} is full" }
        val name = if (bed.name == move.newName) move.oldName else bed.name
        check(there.none { CropNames.key(it.name) == CropNames.key(name) }) { "$name is taken" }
        val back = bed.copy(
            gardenId = move.fromGardenId,
            name = name,
            yardX = move.oldPlacement.yardX,
            yardY = move.oldPlacement.yardY,
        )
        val footprint = back.toModel().footprint
        check(there.none { it.toModel().footprint.overlaps(footprint) }) { "That ground is taken" }
        beds.update(back)
    }

    /** Saves one garden's ZIP code and zone. A null [zipCode] keeps the one it has. */
    suspend fun setGardenZone(gardenId: Long, zone: String, zipCode: String?) = db.transaction {
        val garden = requireActive(gardenId)
        gardens.update(garden.copy(zipCode = zipCode ?: garden.zipCode, zone = zone))
    }

    /** The ZIP code and zone of the garden a bed is in. */
    suspend fun placeOfBed(bedId: Long): Pair<String?, String?> {
        adoptSettingsZone()
        val garden = beds.getById(bedId)?.let { gardens.getById(it.gardenId) }
        return garden?.zipCode to garden?.zone
    }

    /** The id of the garden a bed is in, or null when the bed is gone. */
    suspend fun gardenOfBed(bedId: Long): Long? = beds.getById(bedId)?.gardenId

    /** Saves the open garden's ZIP code and zone, making the first garden if she has none. */
    internal suspend fun setZone(zone: String, zipCode: String? = null) {
        adoptSettingsZone()
        db.transaction {
            val garden = openOrCreate()
            gardens.update(garden.copy(zipCode = zipCode ?: garden.zipCode, zone = zone))
        }
    }

    /** The zone of the garden a bed is in, or null when that garden has none. */
    internal suspend fun zoneOfBed(bedId: Long): String? {
        adoptSettingsZone()
        val bed = beds.getById(bedId) ?: return null
        return gardens.getById(bed.gardenId)?.zone
    }

    /**
     * Moves a ZIP code and zone saved in settings, as before gardens, to the open garden. From then on only the garden
     * holds them. A garden that already has a zone keeps it.
     */
    private suspend fun adoptSettingsZone() {
        val saved = preferences.data.first()
        val zone = saved[SETTINGS_ZONE] ?: return
        db.transaction {
            val garden = openOrCreate()
            if (garden.zone == null) gardens.update(garden.copy(zipCode = saved[SETTINGS_ZIP], zone = zone))
        }
        // Removed only once the garden holds them, so a phone that stops in between tries again.
        preferences.edit {
            it.remove(SETTINGS_ZIP)
            it.remove(SETTINGS_ZONE)
        }
    }

    private suspend fun empty(bed: BedEntity, today: LocalDate) {
        for (planting in plantings.getActiveInBed(bed.id)) {
            if (planting.isPlanned) {
                clearing.cancelPlan(planting.id)
            } else {
                val earliest = earliestClearDate(
                    planting.plantedDate,
                    db.harvestDao().lastDate(planting.id),
                    planting.harvestStartedDate,
                )
                clearing.clear(planting.id, maxOf(today, earliest), planting.notes)
            }
        }
    }

    private fun middle(footprints: List<YardRect>): YardCell {
        if (footprints.isEmpty()) return YardCell(0, 0)
        return YardCell(
            (footprints.minOf { it.left } + footprints.maxOf { it.right }) / 2,
            (footprints.minOf { it.top } + footprints.maxOf { it.bottom }) / 2,
        )
    }

    private suspend fun requireActive(gardenId: Long): GardenEntity {
        val garden = requireNotNull(gardens.getById(gardenId)) { "No garden with id $gardenId" }
        check(garden.removedDate == null) { "Garden $gardenId was removed" }
        return garden
    }

    private suspend fun requireActiveBed(bedId: Long): BedEntity {
        val bed = requireNotNull(beds.getById(bedId)) { "No bed with id $bedId" }
        check(bed.archivedDate == null) { "Bed $bedId is archived" }
        return bed
    }

    private fun cleanName(raw: String): String = CropNames.clean(raw).also {
        require(it.isNotEmpty() && it.codePointLength() <= MAX_NAME_LENGTH) {
            "A garden name is 1 to $MAX_NAME_LENGTH characters"
        }
    }

    private fun requireNameFree(name: String, active: List<GardenEntity>, exceptId: Long?) {
        val key = CropNames.key(name)
        if (active.any { it.id != exceptId && CropNames.key(it.name) == key }) throw GardenNameTakenException(name)
    }

    private fun GardenEntity.toModel() = Garden(id, name, zipCode, zone)

    companion object {
        const val MAX_GARDENS = 10
        const val MAX_NAME_LENGTH = 30

        /** The first garden's name, which the migration to version 10 uses too. */
        internal const val FIRST_NAME = "My garden"
        private val OPEN_GARDEN = longPreferencesKey("open_garden")
        private val SETTINGS_ZIP = stringPreferencesKey("zip_code")
        private val SETTINGS_ZONE = stringPreferencesKey("zone")
    }
}
