package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gardeningapp.data.entity.SeedPacketEntity
import kotlinx.coroutines.flow.Flow

/** A packet joined with its crop's display name. */
data class PacketWithCropName(@Embedded val packet: SeedPacketEntity, val cropName: String)

@Dao
interface SeedPacketDao {
    @Insert
    suspend fun insert(packet: SeedPacketEntity): Long

    @Update
    suspend fun update(packet: SeedPacketEntity)

    @Query("DELETE FROM seed_packets WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM seed_packets WHERE id = :id")
    suspend fun getById(id: Long): SeedPacketEntity?

    @Query(
        """
        SELECT seed_packets.*, crops.name AS cropName FROM seed_packets
        JOIN crops ON crops.id = seed_packets.cropId
        ORDER BY crops.normalizedName, seed_packets.id
        """,
    )
    fun observeAll(): Flow<List<PacketWithCropName>>

    @Query(
        """
        SELECT seed_packets.*, crops.name AS cropName FROM seed_packets
        JOIN crops ON crops.id = seed_packets.cropId
        WHERE seed_packets.id = :id
        """,
    )
    fun observeWithCropName(id: Long): Flow<PacketWithCropName?>

    /** A crop's packets that aren't used up, newest year first (no year last). */
    @Query(
        """
        SELECT seed_packets.*, crops.name AS cropName FROM seed_packets
        JOIN crops ON crops.id = seed_packets.cropId
        WHERE seed_packets.cropId = :cropId AND seed_packets.amount != 'EMPTY'
        ORDER BY seed_packets.year IS NULL, seed_packets.year DESC, seed_packets.id DESC
        """,
    )
    suspend fun getUsableForCrop(cropId: Long): List<PacketWithCropName>

    /** Plantings that came from the packet and went in the ground; planned and canceled ones don't count. */
    @Query(
        """
        SELECT plantings.*, crops.name AS cropName, COALESCE(plantings.clearedBedName, beds.name) AS bedName,
            beds.gardenId AS gardenId, gardens.name AS gardenName, gardens.removedDate IS NOT NULL AS isGardenRemoved,
            (SELECT MIN(date) FROM harvests WHERE plantingId = plantings.id) AS firstHarvestDate
        FROM plantings
        JOIN crops ON crops.id = plantings.cropId
        JOIN beds ON beds.id = plantings.bedId
        JOIN gardens ON gardens.id = beds.gardenId
        WHERE plantings.seedPacketId = :packetId AND plantings.isCanceled = 0 AND plantings.isPlanned = 0
        ORDER BY plantings.plantedDate DESC, plantings.id DESC
        """,
    )
    fun observePlantedFrom(packetId: Long): Flow<List<PlantingWithBedName>>

    @Query(
        """
        SELECT COUNT(*) FROM plantings
        WHERE seedPacketId = :packetId AND isCanceled = 0 AND isPlanned = 0
        """,
    )
    suspend fun countPlantedFrom(packetId: Long): Int

    @Query("SELECT * FROM seed_packets WHERE cropId = :cropId")
    fun observeForCrop(cropId: Long): Flow<List<SeedPacketEntity>>

    /** Every variety any packet has, with its crop, in no particular order. */
    @Query(
        """
        SELECT DISTINCT crops.name AS cropName, seed_packets.variety AS variety FROM seed_packets
        JOIN crops ON crops.id = seed_packets.cropId
        WHERE seed_packets.variety IS NOT NULL
        """,
    )
    suspend fun getVarieties(): List<CropVariety>

    /** Every packet of a crop that has a variety, oldest first. */
    @Query("SELECT * FROM seed_packets WHERE cropId = :cropId AND variety IS NOT NULL ORDER BY id")
    suspend fun getWithVariety(cropId: Long): List<SeedPacketEntity>

    @Query("SELECT COUNT(*) FROM plantings WHERE seedPacketId = :packetId")
    suspend fun countLinked(packetId: Long): Int

    @Query("UPDATE plantings SET seedPacketId = NULL WHERE seedPacketId = :packetId")
    suspend fun unlinkPlantings(packetId: Long)
}
