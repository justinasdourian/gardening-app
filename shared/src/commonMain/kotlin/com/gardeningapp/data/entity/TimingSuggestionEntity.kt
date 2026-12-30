package com.gardeningapp.data.entity

import androidx.room.Entity
import com.gardeningapp.data.Sowing

/**
 * A timing suggestion this phone has received, so the same crop asks only once, even offline. [crop] and [variety] are
 * matching keys (see [com.gardeningapp.data.CropNames.key]), with "" for no variety, and [zone] is the zone's number.
 * The other columns are days after planting, as on [com.gardeningapp.data.timing.TimingSuggestion].
 */
@Entity(tableName = "timing_suggestions", primaryKeys = ["crop", "variety", "sowing", "zone"])
data class TimingSuggestionEntity(
    val crop: String,
    val variety: String,
    val sowing: Sowing,
    val zone: Int,
    val daysToHarvest: Int,
    val thinAtDays: Int?,
    val fertilizeStartDays: Int?,
    val fertilizeEveryDays: Int?,
)
