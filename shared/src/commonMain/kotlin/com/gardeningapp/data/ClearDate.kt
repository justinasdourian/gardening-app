package com.gardeningapp.data

import kotlinx.datetime.LocalDate

/**
 * The first day a planting can come out: its [lastHarvest], or the day she tapped Start harvest ([ownHarvestStart]) when
 * nothing is logged, and never before [plantedDate].
 */
fun earliestClearDate(plantedDate: LocalDate, lastHarvest: LocalDate?, ownHarvestStart: LocalDate?): LocalDate =
    maxOf(plantedDate, lastHarvest ?: ownHarvestStart ?: plantedDate)
