package com.gardeningapp.ui.yard

import androidx.compose.animation.core.CubicBezierEasing

/** How far each part of the first-launch welcome has got: all three run from 0 to 1. */
data class WelcomeFrame(val markAlpha: Float, val writeFraction: Float, val riseFraction: Float)

/** The welcome's motion as a function of time since the splash began to leave. */
object WelcomeTimeline {
    private const val MARK_END = 300L
    private const val WRITE_START = 200L
    private const val WRITE_END = 1_600L
    private const val RISE_START = 1_800L

    /** When the last part settles. */
    const val END_MILLIS = 2_250L

    private val WriteEasing = CubicBezierEasing(0.45f, 0.05f, 0.35f, 1f)

    fun at(elapsedMillis: Long): WelcomeFrame = WelcomeFrame(
        markAlpha = progress(elapsedMillis, 0, MARK_END),
        writeFraction = WriteEasing.transform(progress(elapsedMillis, WRITE_START, WRITE_END)),
        riseFraction = progress(elapsedMillis, RISE_START, END_MILLIS),
    )

    private fun progress(elapsed: Long, start: Long, end: Long): Float =
        ((elapsed - start).toFloat() / (end - start)).coerceIn(0f, 1f)
}
