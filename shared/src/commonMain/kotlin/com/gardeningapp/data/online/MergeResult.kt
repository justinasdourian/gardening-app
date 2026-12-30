package com.gardeningapp.data.online

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/** A planting the phone had added that no longer fits, because its spot is taken or its bed is gone. */
@Serializable
data class LeftOutPlanting(
    val cropName: String,
    val variety: String?,
    val bedName: String,
    val plantedDate: LocalDate,
    val isSown: Boolean,
)

/**
 * What the phone and the account make together. [leftOut] lists the plantings she added that didn't fit, and [givenUp]
 * holds every record of the phone's that lost to the account's copy, as the phone had it.
 */
data class MergeResult(
    val records: List<OnlineRecord>,
    val leftOut: List<LeftOutPlanting>,
    val givenUp: List<OnlineRecord> = emptyList(),
)
