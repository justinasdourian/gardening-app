package com.gardeningapp.ui.yard

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.abs
import kotlinx.coroutines.withTimeoutOrNull

/** What a touch on the map can do. All positions and deltas are in map pixels. */
class YardGestureHandlers(
    val onTap: (Offset) -> Unit,
    val onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
    /** The bed that a drag starting at this point moves at once, or null if a drag there pans. */
    val bedToDragAt: (Offset) -> Long?,
    /** Called on a press-and-hold. Returns the bed it picked up, which then follows the finger, or null for none. */
    val onLongPress: (Offset) -> Long?,
    /** The finger moved [delta] from where it first touched while holding [bedId]. */
    val onBedDrag: (bedId: Long, delta: Offset) -> Unit,
    val onBedDrop: (bedId: Long) -> Unit,
)

/** How far a pinch must change the spread before it counts, so a tap with two fingers still reads as a pinch. */
private const val ZOOM_SLOP = 0.05f

/**
 * One detector for every touch on the map, so tapping, panning, pinching, press-and-hold and bed dragging
 * can't fight over a gesture. A touch that stays within touch slop is a tap at its start, or a press-and-hold
 * once it has lasted long enough. Moving past slop drags the bed [YardGestureHandlers.bedToDragAt] names, or
 * else pans and zooms about the pinch's centroid.
 */
suspend fun PointerInputScope.detectYardGestures(handlers: YardGestureHandlers) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val bedToDrag = handlers.bedToDragAt(down.position)
        val canLongPress = bedToDrag == null
        val settle = if (canLongPress) {
            withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { awaitSlopOrRelease() }
        } else {
            awaitSlopOrRelease()
        }
        when (settle) {
            null -> {
                // Holding on empty yard picks nothing up, and the touch carries on as a pan.
                val picked = handlers.onLongPress(down.position)
                if (picked != null) dragBed(picked, down, handlers) else transform(handlers)
            }

            Settled.Released -> handlers.onTap(down.position)

            Settled.Moved -> if (bedToDrag != null) dragBed(bedToDrag, down, handlers) else transform(handlers)
        }
    }
}

private enum class Settled { Released, Moved }

/** Waits until the touch lifts, or moves or pinches past slop. */
private suspend fun AwaitPointerEventScope.awaitSlopOrRelease(): Settled {
    var totalPan = Offset.Zero
    var totalZoom = 1f
    while (true) {
        val event = awaitPointerEvent()
        if (event.changes.none { it.pressed }) return Settled.Released
        totalPan += event.calculatePan()
        totalZoom *= event.calculateZoom()
        val movedPast = totalPan.getDistance() > viewConfiguration.touchSlop
        val zoomedPast = event.changes.size > 1 && abs(totalZoom - 1f) > ZOOM_SLOP
        if (movedPast || zoomedPast) {
            event.changes.consumeMoves()
            return Settled.Moved
        }
    }
}

private suspend fun AwaitPointerEventScope.transform(handlers: YardGestureHandlers) {
    do {
        val event = awaitPointerEvent()
        val pan = event.calculatePan()
        val zoom = event.calculateZoom()
        if (pan != Offset.Zero ||
            zoom != 1f
        ) {
            handlers.onTransform(event.calculateCentroid(useCurrent = false), pan, zoom)
        }
        event.changes.consumeMoves()
    } while (event.changes.any { it.pressed })
}

/** Reports the first finger's distance from where it touched down until it lifts, then drops the bed. */
private suspend fun AwaitPointerEventScope.dragBed(
    bedId: Long,
    down: PointerInputChange,
    handlers: YardGestureHandlers,
) {
    handlers.onBedDrag(bedId, Offset.Zero)
    do {
        val event = awaitPointerEvent()
        val finger = event.changes.firstOrNull { it.id == down.id } ?: break
        handlers.onBedDrag(bedId, finger.position - down.position)
        event.changes.consumeMoves()
    } while (event.changes.any { it.pressed })
    handlers.onBedDrop(bedId)
}

private fun List<PointerInputChange>.consumeMoves() = forEach { if (it.positionChanged()) it.consume() }
