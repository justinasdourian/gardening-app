package com.gardeningapp.data.online

import kotlinx.datetime.LocalDate

/** A planting the phone had that no longer fits, because its spot is taken or its bed is gone. */
data class LeftOutPlanting(val cropName: String, val variety: String?, val bedName: String, val plantedDate: LocalDate)

/** What the phone and the account make together, and what had to be left out. */
data class MergeResult(val records: List<OnlineRecord>, val leftOut: List<LeftOutPlanting>)
