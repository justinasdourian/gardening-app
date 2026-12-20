package com.gardeningapp.ui.bed

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged

/** What one touch has turned out to be so far. */
private enum class Touch { Undecided, Dragging, Zooming, Ignored }

/**
 * The close-up's touches. A touch that stays put is a tap at [onTap] (in pixels). One finger that moves is offered
 * to [onDragStart] with the spot it went down at; if that claims it, [onDrag] follows the finger and [onDragEnd]
 * reports the lift, and if not the touch does nothing. Two fingers zoom and pan through [onTransform], and a second
 * finger also cancels a drag in progress ([onDragCancel]) or a tap.
 */
suspend fun PointerInputScope.detectBedGestures(
    onTap: (Offset) -> Unit,
    onDragStart: (Offset) -> Boolean,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var touch = Touch.Undecided
        do {
            val event = awaitPointerEvent()
            if (event.changes.count { it.pressed } >= 2) {
                if (touch == Touch.Dragging) onDragCancel()
                touch = Touch.Zooming
                onTransform(event.calculateCentroid(), event.calculatePan(), event.calculateZoom())
                event.changes.forEach { if (it.positionChanged()) it.consume() }
                continue
            }
            val position = event.changes.first().position
            if (touch == Touch.Undecided && (position - down.position).getDistance() > viewConfiguration.touchSlop) {
                touch = if (onDragStart(down.position)) Touch.Dragging else Touch.Ignored
            }
            if (touch == Touch.Dragging) {
                onDrag(position)
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (event.changes.any { it.pressed })
        when (touch) {
            Touch.Undecided -> onTap(down.position)
            Touch.Dragging -> onDragEnd()
            Touch.Zooming, Touch.Ignored -> Unit
        }
    }
}
