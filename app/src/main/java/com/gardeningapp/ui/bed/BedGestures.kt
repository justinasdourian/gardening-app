package com.gardeningapp.ui.bed

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged

/**
 * The close-up's touches. A touch that stays put is a tap at [onTap] (in pixels). Two fingers zoom and pan through
 * [onTransform], and a second finger cancels the tap. One finger moving does nothing yet.
 */
suspend fun PointerInputScope.detectBedGestures(
    onTap: (Offset) -> Unit,
    onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var isTap = true
        do {
            val event = awaitPointerEvent()
            if (event.changes.count { it.pressed } >= 2) {
                isTap = false
                onTransform(event.calculateCentroid(), event.calculatePan(), event.calculateZoom())
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            } else if ((event.changes.first().position - down.position).getDistance() > viewConfiguration.touchSlop) {
                isTap = false
            }
        } while (event.changes.any { it.pressed })
        if (isTap) onTap(down.position)
    }
}
