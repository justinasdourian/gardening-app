package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.gardeningapp.data.entity.CropEntity

@Dao
interface CropDao {
    @Insert
    suspend fun insert(crop: CropEntity): Long

    @Query("SELECT * FROM crops WHERE normalizedName = :normalizedName")
    suspend fun findByNormalizedName(normalizedName: String): CropEntity?

    /**
     * Crop names for autocomplete. Only crops used by at least one planting are offered,
     * so a typo that was later corrected stops appearing.
     * [escapedPrefix] must be a normalized key with LIKE wildcards escaped.
     */
    @Query(
        """
        SELECT crops.name FROM crops
        WHERE crops.normalizedName LIKE :escapedPrefix || '%' ESCAPE '\'
          AND EXISTS (SELECT 1 FROM plantings WHERE plantings.cropId = crops.id)
        ORDER BY crops.normalizedName
        LIMIT :limit
        """,
    )
    suspend fun suggestNames(escapedPrefix: String, limit: Int): List<String>
}
