package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gardeningapp.data.entity.PlantingEntity
import kotlinx.coroutines.flow.Flow

/** A planting joined with its crop's display name. */
data class PlantingWithCropName(
    @Embedded val planting: PlantingEntity,
    val cropName: String,
)

@Dao
interface PlantingDao {
    @Insert
    suspend fun insert(planting: PlantingEntity): Long

    @Update
    suspend fun update(planting: PlantingEntity)

    @Query("SELECT * FROM plantings WHERE id = :id")
    suspend fun getById(id: Long): PlantingEntity?

    @Query(
        """
        SELECT plantings.*, crops.name AS cropName FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        WHERE plantings.id = :id
        """,
    )
    suspend fun getWithCropName(id: Long): PlantingWithCropName?

    @Query(
        """
        SELECT * FROM plantings
        WHERE bedId = :bedId AND rowIndex = :row AND columnIndex = :column
          AND removedDate IS NULL
        """,
    )
    suspend fun getActiveAt(bedId: Long, row: Int, column: Int): PlantingEntity?

    /** Everything currently in the ground (including future-dated "planned" plantings). */
    @Query(
        """
        SELECT plantings.*, crops.name AS cropName FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        WHERE plantings.bedId = :bedId AND plantings.removedDate IS NULL
        ORDER BY plantings.rowIndex, plantings.columnIndex
        """,
    )
    fun observeActive(bedId: Long): Flow<List<PlantingWithCropName>>

    /** All plantings ever made in one square, newest first. */
    @Query(
        """
        SELECT plantings.*, crops.name AS cropName FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        WHERE plantings.bedId = :bedId AND plantings.rowIndex = :row
          AND plantings.columnIndex = :column
        ORDER BY plantings.plantedDate DESC, plantings.id DESC
        """,
    )
    suspend fun getHistory(bedId: Long, row: Int, column: Int): List<PlantingWithCropName>

    /**
     * Varieties previously used with a crop, for autocomplete, deduplicated case-insensitively.
     * [escapedPrefix] must have LIKE wildcards escaped.
     */
    @Query(
        """
        SELECT variety FROM plantings
        WHERE cropId = :cropId AND variety IS NOT NULL
          AND variety LIKE :escapedPrefix || '%' ESCAPE '\'
        GROUP BY variety COLLATE NOCASE
        ORDER BY variety COLLATE NOCASE
        LIMIT :limit
        """,
    )
    suspend fun suggestVarieties(cropId: Long, escapedPrefix: String, limit: Int): List<String>
}
