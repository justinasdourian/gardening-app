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

    /** Saves a crop's answers under its new key too, replacing any that key already had. */
    @Query(
        "INSERT OR REPLACE INTO timing_suggestions " +
            "SELECT :to, variety, sowing, zone, daysToHarvest, thinAtDays, fertilizeStartDays, fertilizeEveryDays " +
            "FROM timing_suggestions WHERE crop = :from",
    )
    suspend fun copyCrop(from: String, to: String)

    /** The same for one variety of a crop. */
    @Query(
        "INSERT OR REPLACE INTO timing_suggestions " +
            "SELECT crop, :to, sowing, zone, daysToHarvest, thinAtDays, fertilizeStartDays, fertilizeEveryDays " +
            "FROM timing_suggestions WHERE crop = :crop AND variety = :from",
    )
    suspend fun copyVariety(crop: String, from: String, to: String)
}
