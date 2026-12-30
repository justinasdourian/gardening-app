package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gardeningapp.data.entity.PlantingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** A planting with its crop's display name and the bed name History shows for it. */
data class PlantingWithBedName(
    @Embedded val planting: PlantingEntity,
    val cropName: String,
    val bedName: String,
    val gardenId: Long,
    val gardenName: String,
    val isGardenRemoved: Boolean,
    val firstHarvestDate: LocalDate?,
)

/** A planting joined with its crop's display name and the day of its first logged harvest. */
data class PlantingWithCropName(
    @Embedded val planting: PlantingEntity,
    val cropName: String,
    val firstHarvestDate: LocalDate?,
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
        SELECT plantings.*, crops.name AS cropName,
            (SELECT MIN(date) FROM harvests WHERE plantingId = plantings.id) AS firstHarvestDate
        FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        WHERE plantings.id = :id
        """,
    )
    suspend fun getWithCropName(id: Long): PlantingWithCropName?

    /** Everything currently in the ground (planned plantings included). */
    @Query(
        """
        SELECT plantings.*, crops.name AS cropName,
            (SELECT MIN(date) FROM harvests WHERE plantingId = plantings.id) AS firstHarvestDate
        FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        WHERE plantings.bedId = :bedId AND plantings.removedDate IS NULL
        ORDER BY plantings.areaTop, plantings.areaLeft, plantings.id
        """,
    )
    fun observeActive(bedId: Long): Flow<List<PlantingWithCropName>>

    /** Active plantings in every bed that is still on the map, in one query. */
    @Query(
        """
        SELECT plantings.*, crops.name AS cropName,
            (SELECT MIN(date) FROM harvests WHERE plantingId = plantings.id) AS firstHarvestDate
        FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        JOIN beds ON beds.id = plantings.bedId
        WHERE plantings.removedDate IS NULL AND beds.archivedDate IS NULL
        ORDER BY plantings.bedId, plantings.areaTop, plantings.areaLeft, plantings.id
        """,
    )
    fun observeActiveInAllBeds(): Flow<List<PlantingWithCropName>>

    @Query("SELECT * FROM plantings WHERE bedId = :bedId AND removedDate IS NULL ORDER BY areaTop, areaLeft, id")
    suspend fun getActiveInBed(bedId: Long): List<PlantingEntity>

    @Query("SELECT COUNT(*) FROM plantings WHERE bedId = :bedId")
    suspend fun countInBed(bedId: Long): Int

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
     * Every planting that has gone in the ground, planned and canceled ones excluded, newest planted first.
     * The bed name is the one saved at clearing, or the bed's current name while the crop grows.
     */
    @Query(
        """
        SELECT plantings.*, crops.name AS cropName, COALESCE(plantings.clearedBedName, beds.name) AS bedName,
            beds.gardenId AS gardenId, gardens.name AS gardenName, gardens.removedDate IS NOT NULL AS isGardenRemoved,
            (SELECT MIN(date) FROM harvests WHERE plantingId = plantings.id) AS firstHarvestDate
        FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        JOIN beds ON beds.id = plantings.bedId
        JOIN gardens ON gardens.id = beds.gardenId
        WHERE plantings.isCanceled = 0 AND plantings.isPlanned = 0
        ORDER BY plantings.plantedDate DESC, plantings.id DESC
        """,
    )
    fun observeHistory(): Flow<List<PlantingWithBedName>>

    /** Every planting of a crop, in any state. */
    @Query("SELECT * FROM plantings WHERE cropId = :cropId ORDER BY id")
    suspend fun getForCrop(cropId: Long): List<PlantingEntity>

    /** The plantings still in their beds that came from a packet. */
    @Query("SELECT * FROM plantings WHERE seedPacketId = :packetId AND removedDate IS NULL ORDER BY id")
    suspend fun getActiveFromPacket(packetId: Long): List<PlantingEntity>

    /** One planting for the details screen, whatever its bed's state. Canceled plantings are not History. */
    @Query(
        """
        SELECT plantings.*, crops.name AS cropName, COALESCE(plantings.clearedBedName, beds.name) AS bedName,
            beds.gardenId AS gardenId, gardens.name AS gardenName, gardens.removedDate IS NOT NULL AS isGardenRemoved,
            (SELECT MIN(date) FROM harvests WHERE plantingId = plantings.id) AS firstHarvestDate
        FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        JOIN beds ON beds.id = plantings.bedId
        JOIN gardens ON gardens.id = beds.gardenId
        WHERE plantings.id = :id AND plantings.isCanceled = 0
        """,
    )
    fun observeWithBedName(id: Long): Flow<PlantingWithBedName?>
}
