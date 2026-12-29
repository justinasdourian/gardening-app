package com.gardeningapp.data.timing

import com.gardeningapp.data.entity.TimingSuggestionEntity

/**
 * Typical timing for one crop in one zone, in days after planting. A null [thinAtDays] or [fertilizeStartDays] means
 * the crop needs no thinning or fertilizer, and a null [fertilizeEveryDays] that it is fertilized once.
 */
data class TimingSuggestion(
    val daysToHarvest: Int,
    val thinAtDays: Int?,
    val fertilizeStartDays: Int?,
    val fertilizeEveryDays: Int?,
)

internal fun TimingSuggestionEntity.toModel() =
    TimingSuggestion(daysToHarvest, thinAtDays, fertilizeStartDays, fertilizeEveryDays)
