package com.gardeningapp.data

import kotlinx.datetime.LocalDate

/** One logged picking: the day, and her [details] or null. */
data class Harvest(val id: Long, val plantingId: Long, val date: LocalDate, val details: String?)
