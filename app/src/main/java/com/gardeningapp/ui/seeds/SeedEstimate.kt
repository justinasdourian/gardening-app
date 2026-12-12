package com.gardeningapp.ui.seeds

import com.gardeningapp.data.SeedAmount
import kotlin.math.roundToInt

/** How many seeds a packet row says are left. */
sealed interface SeedEstimate {
    /** A full packet: the count on the packet. */
    data class Total(val count: Int) : SeedEstimate

    /** A partly used packet: a rounded guess. */
    data class About(val count: Int) : SeedEstimate
}

private const val SOME_SHARE = 0.5
private const val LOW_SHARE = 0.2
private const val COARSE_FROM = 200
private const val COARSE_STEP = 50
private const val MEDIUM_FROM = 20
private const val MEDIUM_STEP = 5

/**
 * What a row says about seeds left, or null when the packet's count is unknown or it is used up. Some counts as
 * half the seeds and Low as a fifth, rounded to the nearest 5 from 20 and to the nearest 50 from 200, never to 0.
 */
fun seedEstimate(amount: SeedAmount, seedCount: Int?): SeedEstimate? {
    if (seedCount == null) return null
    return when (amount) {
        SeedAmount.Full -> SeedEstimate.Total(seedCount)
        SeedAmount.Some -> SeedEstimate.About(roughly(seedCount * SOME_SHARE))
        SeedAmount.Low -> SeedEstimate.About(roughly(seedCount * LOW_SHARE))
        SeedAmount.Empty -> null
    }
}

private fun roughly(count: Double): Int {
    val step = when {
        count >= COARSE_FROM -> COARSE_STEP
        count >= MEDIUM_FROM -> MEDIUM_STEP
        else -> 1
    }
    return ((count / step).roundToInt() * step).coerceAtLeast(1)
}
