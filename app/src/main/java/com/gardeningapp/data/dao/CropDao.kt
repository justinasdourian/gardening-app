package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.entity.CropEntity
import kotlinx.coroutines.flow.Flow

/** A crop name for autocomplete, with how many of its packets aren't used up. */
data class CropSuggestionRow(val name: String, val packetsOnHand: Int)

@Dao
interface CropDao {
    @Insert
    suspend fun insert(crop: CropEntity): Long

    @Update
    suspend fun update(crop: CropEntity)

    @Query("UPDATE crops SET sowing = :sowing WHERE id = :id")
    suspend fun setSowing(id: Long, sowing: Sowing)

    @Query("SELECT * FROM crops WHERE id = :id")
    suspend fun getById(id: Long): CropEntity?

    @Query("SELECT * FROM crops WHERE id = :id")
    fun observeById(id: Long): Flow<CropEntity?>

    /** Names of crops a planting or packet uses. A crop nothing uses is an orphan and counts as free. */
    @Query(
        """
        SELECT name FROM crops
        WHERE EXISTS (SELECT 1 FROM plantings WHERE plantings.cropId = crops.id)
           OR EXISTS (SELECT 1 FROM seed_packets WHERE seed_packets.cropId = crops.id)
        ORDER BY normalizedName
        """,
    )
    fun observeNames(): Flow<List<String>>

    /** Whether any planting or packet uses the crop. */
    @Query(
        """
        SELECT EXISTS (SELECT 1 FROM plantings WHERE cropId = :cropId)
            OR EXISTS (SELECT 1 FROM seed_packets WHERE cropId = :cropId)
        """,
    )
    suspend fun isUsed(cropId: Long): Boolean

    @Query("DELETE FROM crops WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM crops WHERE normalizedName = :normalizedName")
    suspend fun findByNormalizedName(normalizedName: String): CropEntity?

    /**
     * Crops for autocomplete. Only crops used by at least one planting or packet are offered,
     * so a typo that was later corrected stops appearing.
     * [escapedPrefix] must be a normalized key with LIKE wildcards escaped.
     */
    @Query(
        """
        SELECT crops.name AS name,
          (SELECT COUNT(*) FROM seed_packets
           WHERE seed_packets.cropId = crops.id AND seed_packets.amount != 'EMPTY') AS packetsOnHand
        FROM crops
        WHERE crops.normalizedName LIKE :escapedPrefix || '%' ESCAPE '\'
          AND (EXISTS (SELECT 1 FROM plantings WHERE plantings.cropId = crops.id)
            OR EXISTS (SELECT 1 FROM seed_packets WHERE seed_packets.cropId = crops.id))
        ORDER BY crops.normalizedName
        LIMIT :limit
        """,
    )
    suspend fun suggest(escapedPrefix: String, limit: Int): List<CropSuggestionRow>
}
