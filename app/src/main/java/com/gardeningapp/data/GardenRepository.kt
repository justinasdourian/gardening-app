package com.gardeningapp.data

import androidx.room.withTransaction
import com.gardeningapp.data.dao.PlantingWithCropName
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.PlantingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * The single entry point the UI uses for garden data. Owns input normalization and
 * validation; the database enforces the invariants that matter most (one active planting
 * per square, unique crop names) as a backstop.
 *
 * Invalid input throws [IllegalArgumentException]; planting into a taken square throws
 * [SquareOccupiedException].
 */
class GardenRepository(private val db: GardenDatabase) {
    private val beds = db.bedDao()
    private val crops = db.cropDao()
    private val plantings = db.plantingDao()

    /** Returns the user's bed, creating the v1 default 4x8 bed on first run. */
    suspend fun getOrCreateDefaultBed(): Bed = db.withTransaction {
        val existing = beds.getFirst()
        val entity = existing ?: BedEntity(
            name = DEFAULT_BED_NAME,
            widthSquares = DEFAULT_BED_COLUMNS,
            lengthSquares = DEFAULT_BED_ROWS,
        ).let { it.copy(id = beds.insert(it)) }
        entity.toModel()
    }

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
        val bed = requireBed(bedId)
        require(row in 0 until bed.lengthSquares) { "Row $row is outside bed ${bed.id}" }
        require(column in 0 until bed.widthSquares) { "Column $column is outside bed ${bed.id}" }
        require(plantCount >= 1) { "Plant count must be at least 1" }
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
        require(plantCount >= 1) { "Plant count must be at least 1" }
        existing.removedDate?.let { removed ->
            require(!plantedDate.isAfter(removed)) { "Planted date can't be after removed date" }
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
        require(!removedDate.isBefore(existing.plantedDate)) {
            "Removed date can't be before planted date"
        }
        plantings.update(existing.withRemovedDate(removedDate))
    }

    /** Crop names used before that start with [prefix], case-insensitively. */
    suspend fun suggestCropNames(prefix: String, limit: Int = SUGGESTION_LIMIT): List<String> =
        crops.suggestNames(CropNames.escapeLike(CropNames.key(prefix)), limit)

    /** Varieties used before with [cropName] that start with [prefix]. */
    suspend fun suggestVarieties(
        cropName: String,
        prefix: String,
        limit: Int = SUGGESTION_LIMIT,
    ): List<String> {
        val crop = crops.findByNormalizedName(CropNames.key(cropName)) ?: return emptyList()
        return plantings.suggestVarieties(crop.id, CropNames.escapeLike(CropNames.clean(prefix)), limit)
    }

    private suspend fun getOrCreateCrop(rawName: String): CropEntity {
        val name = CropNames.clean(rawName)
        require(name.isNotEmpty()) { "Crop name can't be blank" }
        val key = CropNames.key(name)
        return crops.findByNormalizedName(key)
            ?: CropEntity(name = name, normalizedName = key).let { it.copy(id = crops.insert(it)) }
    }

    private suspend fun requireBed(id: Long): BedEntity =
        requireNotNull(beds.getById(id)) { "No bed with id $id" }

    private suspend fun requirePlanting(id: Long): PlantingEntity =
        requireNotNull(plantings.getById(id)) { "No planting with id $id" }

    companion object {
        const val DEFAULT_BED_NAME = "Bed 1"
        const val DEFAULT_BED_COLUMNS = 4
        const val DEFAULT_BED_ROWS = 8
        const val SUGGESTION_LIMIT = 10
    }
}

private fun BedEntity.toModel() = Bed(id = id, name = name, columns = widthSquares, rows = lengthSquares)

private fun PlantingWithCropName.toModel() = Planting(
    id = planting.id,
    bedId = planting.bedId,
    row = planting.rowIndex,
    column = planting.columnIndex,
    cropName = cropName,
    variety = planting.variety,
    plantCount = planting.plantCount,
    plantedDate = planting.plantedDate,
    removedDate = planting.removedDate,
)
