package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gardeningapp.data.entity.PlantingEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** A planting with its crop's display name and the bed name History shows for it. */
data class PlantingWithBedName(@Embedded val planting: PlantingEntity, val cropName: String, val bedName: String)

/** A planting joined with its crop's display name. */
data class PlantingWithCropName(@Embedded val planting: PlantingEntity, val cropName: String)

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

    /** Active plantings in every bed that is still on the map, in one query. */
    @Query(
        """
        SELECT plantings.*, crops.name AS cropName FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        JOIN beds ON beds.id = plantings.bedId
        WHERE plantings.removedDate IS NULL AND beds.archivedDate IS NULL
        ORDER BY plantings.bedId, plantings.rowIndex, plantings.columnIndex
        """,
    )
    fun observeActiveInYard(): Flow<List<PlantingWithCropName>>

    @Query("SELECT * FROM plantings WHERE bedId = :bedId AND removedDate IS NULL ORDER BY rowIndex, columnIndex")
    suspend fun getActiveInBed(bedId: Long): List<PlantingEntity>

    @Query("SELECT COUNT(*) FROM plantings WHERE bedId = :bedId")
    suspend fun countInBed(bedId: Long): Int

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

    @Query("SELECT * FROM plantings WHERE cropId = :cropId")
    fun observeForCrop(cropId: Long): Flow<List<PlantingEntity>>

    /** Every variety any planting has, with its crop, in no particular order. */
    @Query(
        """
        SELECT DISTINCT crops.name AS cropName, plantings.variety AS variety FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        WHERE plantings.variety IS NOT NULL
        """,
    )
    suspend fun getVarieties(): List<CropVariety>

    /** Every planting of a crop that has a variety, oldest first, cleared and canceled included. */
    @Query("SELECT * FROM plantings WHERE cropId = :cropId AND variety IS NOT NULL ORDER BY id")
    suspend fun getWithVariety(cropId: Long): List<PlantingEntity>

    /**
     * Every planting that was in the ground on [today] or earlier, canceled ones excluded, newest planted first.
     * The bed name is the one saved at clearing, or the bed's current name while the crop grows.
     */
    @Query(
        """
        SELECT plantings.*, crops.name AS cropName, COALESCE(plantings.clearedBedName, beds.name) AS bedName
        FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        JOIN beds ON beds.id = plantings.bedId
        WHERE plantings.isCanceled = 0 AND plantings.plantedDate <= :today
        ORDER BY plantings.plantedDate DESC, plantings.id DESC
        """,
    )
    fun observeHistory(today: LocalDate): Flow<List<PlantingWithBedName>>

    /** One planting for the details screen, whatever its bed's state. Canceled plantings are not History. */
    @Query(
        """
        SELECT plantings.*, crops.name AS cropName, COALESCE(plantings.clearedBedName, beds.name) AS bedName
        FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        JOIN beds ON beds.id = plantings.bedId
        WHERE plantings.id = :id AND plantings.isCanceled = 0
        """,
    )
    fun observeWithBedName(id: Long): Flow<PlantingWithBedName?>
}
