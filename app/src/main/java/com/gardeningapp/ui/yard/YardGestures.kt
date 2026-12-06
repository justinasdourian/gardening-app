package com.gardeningapp.ui.yard

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged

/**
 * One detector for every touch on the map, so tapping, dragging and pinching can't fight over a gesture.
 * A touch that stays within touch slop is a tap at its start; anything else pans and zooms. Pan and zoom
 * are reported about the pinch's centroid, in pixels.
 */
suspend fun PointerInputScope.detectYardGestures(
    onTap: (Offset) -> Unit,
    onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var isTransforming = false
        var totalPan = Offset.Zero
        var totalZoom = 1f
        do {
            val event = awaitPointerEvent()
            val pan = event.calculatePan()
            val zoom = event.calculateZoom()
            if (!isTransforming) {
                totalPan += pan
                totalZoom *= zoom
                val movedPast = totalPan.getDistance() > viewConfiguration.touchSlop
                val zoomedPast = event.changes.size > 1 && kotlin.math.abs(totalZoom - 1f) > ZOOM_SLOP
                isTransforming = movedPast || zoomedPast
            } else if (pan != Offset.Zero || zoom != 1f) {
                onTransform(event.calculateCentroid(useCurrent = false), pan, zoom)
            }
            if (isTransforming) event.changes.forEach { if (it.positionChanged()) it.consume() }
        } while (event.changes.any { it.pressed })
        if (!isTransforming) onTap(down.position)
    }
}

/** How far a pinch must change the spread before it counts, so a tap with two fingers still reads as a pinch. */
private const val ZOOM_SLOP = 0.05f
