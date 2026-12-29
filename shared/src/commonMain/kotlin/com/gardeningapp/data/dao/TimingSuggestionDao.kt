package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.entity.TimingSuggestionEntity

/** The timing suggestions this phone has received. */
@Dao
interface TimingSuggestionDao {
    @Upsert
    suspend fun upsert(suggestion: TimingSuggestionEntity)

    @Query(
        "SELECT * FROM timing_suggestions " +
            "WHERE crop = :crop AND variety = :variety AND sowing = :sowing AND zone = :zone",
    )
    suspend fun find(crop: String, variety: String, sowing: Sowing, zone: Int): TimingSuggestionEntity?
}
