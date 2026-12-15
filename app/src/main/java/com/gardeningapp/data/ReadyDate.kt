package com.gardeningapp.data

import java.time.LocalDate

/** When a packet estimates a planting will be ready: one date, or [first] to [last] when it gives a range. */
data class ReadyDate(val first: LocalDate, val last: LocalDate) {
    val isRange: Boolean get() = first != last

    companion object {
        /** The estimate for something planted on [plantedDate], or null when the packet gives no days to maturity. */
        fun estimate(plantedDate: LocalDate, daysToMaturity: DayRange?): ReadyDate? = daysToMaturity?.let {
            ReadyDate(plantedDate.plusDays(it.min.toLong()), plantedDate.plusDays(it.max.toLong()))
        }
    }
}
