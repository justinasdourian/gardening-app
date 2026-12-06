package com.gardeningapp.data

import androidx.room.withTransaction
import com.gardeningapp.data.dao.PlantingWithCropName
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.PlantingEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The UI's only entry point for garden data. Cleans and validates input; the database
 * enforces the same key rules as a backstop.
 *
 * Invalid input throws [IllegalArgumentException]. Planting into a taken square throws
 * [SquareOccupiedException]. Every bed write runs in one transaction that re-reads the active beds, so the
 * size, 20-bed and overlap limits hold even when two edits race.
 */
class GardenRepository(private val db: GardenDatabase) {
    private val beds = db.bedDao()
    private val crops = db.cropDao()
    private val plantings = db.plantingDao()

    /** Active beds, updated live. Archived beds are not on the map. */
    fun observeYard(): Flow<List<Bed>> = beds.observeActive().map { rows -> rows.map { it.toModel() } }

    /** Active plantings in every active bed, in one query, updated live. */
    fun observeYardPlantings(): Flow<List<Planting>> =
        plantings.observeActiveInYard().map { rows -> rows.map { it.toModel() } }

    /**
     * Adds a bed of [rowCount] by [columnCount] feet, 1 to 10 each. Returns its id.
     *
     * @throws BedLimitException when the yard already has [MAX_BEDS] active beds.
     * @throws BedOverlapException when the bed would sit on another active bed.
     * @throws BedNameTakenException when another active bed has the same name, ignoring case.
     */
    suspend fun addBed(name: String, rowCount: Int, columnCount: Int, placement: BedPlacement): Long =
        db.withTransaction {
            val active = beds.getActive()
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
    suspend fun placeBed(bedId: Long, placement: BedPlacement) = db.withTransaction {
        val existing = requireActiveBed(bedId)
        val moved = existing.copy(
            yardX = placement.yardX,
            yardY = placement.yardY,
            quarterTurns = placement.quarterTurns,
        )
        requireNoOverlap(moved.toModel(), beds.getActive())
        beds.update(moved)
    }

    /** @throws BedNameTakenException when another active bed has the same name, ignoring case. */
    suspend fun renameBed(bedId: Long, name: String) = db.withTransaction {
        val bed = requireActiveBed(bedId)
        val cleanName = cleanBedName(name)
        requireNameFree(cleanName, beds.getActive(), exceptBedId = bedId)
        beds.update(bed.copy(name = cleanName))
    }

    /**
     * Removes a bed from the map: deletes it if it never had a planting, otherwise archives it on [today]
     * so its history stays.
     *
     * @throws BedNotEmptyException when any active or planned planting is still in it.
     */
    suspend fun removeBed(bedId: Long, today: LocalDate): BedRemoval = db.withTransaction {
        val bed = requireActiveBed(bedId)
        val occupied = plantings.getActiveInBed(bedId)
        if (occupied.isNotEmpty()) {
            throw BedNotEmptyException(occupied.map { BedSquare(it.rowIndex, it.columnIndex) })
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

    /** "Bed N" for the lowest N that no active bed uses, so a removed bed's number is reused. */
    suspend fun nextDefaultBedName(): String {
        val used = beds.getActive().map { CropNames.key(it.name) }.toSet()
        return generateSequence(1) { it + 1 }.map { "$BED_NAME_PREFIX$it" }.first { CropNames.key(it) !in used }
    }

    /** A spot for a new bed, as close as possible to the yard cell [near] without touching other beds. */
    suspend fun findOpenPlacement(rowCount: Int, columnCount: Int, near: YardCell): BedPlacement =
        YardGeometry.findOpenPlacement(columnCount, rowCount, near, beds.getActive().map { it.toModel().footprint })

    /** Active plantings in a bed (one per occupied square), updated live. */
    fun observeActivePlantings(bedId: Long): Flow<List<Planting>> =
        plantings.observeActive(bedId).map { rows -> rows.map { it.toModel() } }

    suspend fun getPlanting(id: Long): Planting? = plantings.getWithCropName(id)?.toModel()

    /** Every planting ever made in a square, newest first. */
    suspend fun getSquareHistory(bedId: Long, row: Int, column: Int): List<Planting> =
        plantings.getHistory(bedId, row, column).map { it.toModel() }

    /** Plants a crop in an empty square. Returns the new planting's id. */
    suspend fun plant(
        bedId: Long,
        row: Int,
        column: Int,
        cropName: String,
        variety: String? = null,
        plantCount: Int = 1,
        plantedDate: LocalDate,
    ): Long = db.withTransaction {
        val bed = requireActiveBed(bedId)
        require(row in 0 until bed.rowCount) { "Row $row is outside bed ${bed.id}" }
        require(column in 0 until bed.columnCount) { "Column $column is outside bed ${bed.id}" }
        requireValidPlantCount(plantCount)
        if (plantings.getActiveAt(bedId, row, column) != null) {
            throw SquareOccupiedException(bedId, row, column)
        }
        val crop = getOrCreateCrop(cropName)
        plantings.insert(
            PlantingEntity(
                bedId = bedId,
                rowIndex = row,
                columnIndex = column,
                cropId = crop.id,
                variety = CropNames.cleanVariety(variety),
                plantCount = plantCount,
                plantedDate = plantedDate,
                removedDate = null,
            ),
        )
    }

    /** Fixes the details of an existing planting. Does not change its square or removal. */
    suspend fun updatePlanting(
        plantingId: Long,
        cropName: String,
        variety: String?,
        plantCount: Int,
        plantedDate: LocalDate,
    ) = db.withTransaction {
        val existing = requirePlanting(plantingId)
        requireValidPlantCount(plantCount)
        existing.removedDate?.let { removed ->
            require(plantedDate <= removed) { "Planted date can't be after removed date" }
        }
        val crop = getOrCreateCrop(cropName)
        plantings.update(
            existing.copy(
                cropId = crop.id,
                variety = CropNames.cleanVariety(variety),
                plantCount = plantCount,
                plantedDate = plantedDate,
            ),
        )
    }

    /** Clears a square: records when the crop came out and keeps the planting as history. */
    suspend fun clearSquare(plantingId: Long, removedDate: LocalDate) = db.withTransaction {
        val existing = requirePlanting(plantingId)
        require(existing.removedDate == null) { "Planting $plantingId is already cleared" }
        require(removedDate >= existing.plantedDate) { "Removed date can't be before planted date" }
        plantings.update(existing.withRemovedDate(removedDate))
    }

    /** Crop names used before that start with [prefix], case-insensitively. */
    suspend fun suggestCropNames(prefix: String, limit: Int = SUGGESTION_LIMIT): List<String> =
        crops.suggestNames(CropNames.escapeLike(CropNames.key(prefix)), limit)

    /** Varieties used before with [cropName] that start with [prefix]. */
    suspend fun suggestVarieties(cropName: String, prefix: String, limit: Int = SUGGESTION_LIMIT): List<String> {
        val crop = crops.findByNormalizedName(CropNames.key(cropName)) ?: return emptyList()
        val escapedPrefix = CropNames.escapeLike(CropNames.clean(prefix))
        return plantings.suggestVarieties(crop.id, escapedPrefix, limit)
    }

    private suspend fun getOrCreateCrop(rawName: String): CropEntity {
        val name = CropNames.clean(rawName)
        require(name.isNotEmpty()) { "Crop name can't be blank" }
        val key = CropNames.key(name)
        crops.findByNormalizedName(key)?.let { return it }
        val crop = CropEntity(name = name, normalizedName = key)
        return crop.copy(id = crops.insert(crop))
    }

    private fun requireValidPlantCount(plantCount: Int) {
        require(plantCount >= 1) { "Plant count must be at least 1" }
    }

    private suspend fun requireActiveBed(id: Long): BedEntity {
        val bed = requireNotNull(beds.getById(id)) { "No bed with id $id" }
        check(bed.archivedDate == null) { "Bed $id is archived" }
        return bed
    }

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
        const val MAX_BEDS = 20

        /** Feet per side of a bed. */
        val BED_SIZE_RANGE: IntRange = BedEntity.SIZE_RANGE
        private const val BED_NAME_PREFIX = "Bed "
        const val SUGGESTION_LIMIT = 10
    }
}

private fun BedEntity.toModel() = Bed(
    id = id,
    name = name,
    rowCount = rowCount,
    columnCount = columnCount,
    placement = BedPlacement(yardX, yardY, quarterTurns),
)

private fun PlantingWithCropName.toModel() = Planting(
    id = planting.id,
    bedId = planting.bedId,
    row = planting.rowIndex,
    column = planting.columnIndex,
    cropId = planting.cropId,
    cropName = cropName,
    variety = planting.variety,
    plantCount = planting.plantCount,
    plantedDate = planting.plantedDate,
    removedDate = planting.removedDate,
)
