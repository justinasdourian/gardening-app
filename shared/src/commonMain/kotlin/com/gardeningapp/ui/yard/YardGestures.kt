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
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.pow
import kotlinx.coroutines.withTimeoutOrNull

/** What a press and hold picked up. */
sealed interface YardHold {
    /** Nothing, so a finger that moves next pans. */
    data object Nothing : YardHold

    /** Something that stays where it is, so the rest of the touch does nothing. */
    data object Taken : YardHold

    /** The bed [bedId], or the outline of a new one, which then follows the finger. */
    data class Bed(val bedId: Long) : YardHold

    /** A planting, lifted already, which then follows the finger. */
    data object Planting : YardHold
}

/** Moving a lifted planting. All positions are in map pixels. */
class YardLiftHandlers(
    /** Whether a drag from here lifts the selected or new planting at once. */
    val isOnLiftable: (Offset) -> Boolean,
    /** Lifts that planting, held where the finger went down. */
    val onStart: (Offset) -> Unit,
    val onMove: (Offset) -> Unit,
    val onDrop: () -> Unit,
    /** A second finger came down: the planting goes back as it was. */
    val onCancel: () -> Unit,
)

/** Resizing a planting by one of its handles. All positions are in map pixels. */
class YardResizeHandlers(
    val isOnHandle: (Offset) -> Boolean,
    val onStart: (Offset) -> Unit,
    val onResize: (Offset) -> Unit,
    val onEnd: () -> Unit,
    /** A second finger came down: the planting goes back as it was. */
    val onCancel: () -> Unit,
)

/** What a touch on the map can do. All positions and deltas are in map pixels. */
class YardGestureHandlers(
    val onTap: (Offset) -> Unit,
    val onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
    /** True when a tap here lands on open ground, where a second tap may start a one-finger zoom. */
    val isOpenGround: (Offset) -> Boolean,
    /** The bed that a drag starting at this point moves at once, or null if a drag there pans. */
    val bedToDragAt: (Offset) -> Long?,
    /** Called on a press-and-hold. */
    val onLongPress: (Offset) -> YardHold,
    /** The finger moved [delta] from where it first touched while holding [bedId]. */
    val onBedDrag: (bedId: Long, delta: Offset) -> Unit,
    val onBedDrop: (bedId: Long) -> Unit,
    val resize: YardResizeHandlers,
    val lift: YardLiftHandlers,
)

/** How far a pinch must change the spread before it counts, so a tap with two fingers still reads as a pinch. */
private const val ZOOM_SLOP = 0.05f

/** Dragging this far down after a double tap doubles the zoom. */
private val DragZoomDistancePerDoubling = 120.dp

/** How far the second tap of a double tap may land from the first, like the system's own limit. */
private val DoubleTapSlop = 100.dp

/**
 * The zoom factor for a finger that moved [deltaY] pixels down after a double tap: down zooms in, up zooms out,
 * and every [pixelsPerDoubling] pixels doubles or halves the zoom.
 */
fun dragZoomFactor(deltaY: Float, pixelsPerDoubling: Float): Float = 2f.pow(deltaY / pixelsPerDoubling)

/**
 * One detector for every touch on the map, so tapping, panning, pinching, press-and-hold, resizing, bed dragging and
 * one-finger zoom can't fight over a gesture. A touch that stays within touch slop is a tap at its start, or a
 * press-and-hold once it has lasted long enough. Moving past slop resizes the planting whose handle it began on,
 * lifts the selected or new planting it began inside, or
 * drags the bed [YardGestureHandlers.bedToDragAt] names, or else pans and zooms about the pinch's centroid. A tap on open ground waits for a second touch, which
 * zooms as it moves up or down; a tap on a bed or its tag acts at once.
 */
suspend fun PointerInputScope.detectYardGestures(handlers: YardGestureHandlers) {
    awaitEachGesture {
        var down = awaitFirstDown(requireUnconsumed = false)
        while (true) down = handleGesture(down, handlers) ?: break
    }
}

/** Handles the touch that began at [down]. Returns the next touch when one that came too soon turned out to be separate. */
private suspend fun AwaitPointerEventScope.handleGesture(
    down: PointerInputChange,
    handlers: YardGestureHandlers,
): PointerInputChange? {
    val isHandle = handlers.resize.isOnHandle(down.position)
    val bedToDrag = if (isHandle) null else handlers.bedToDragAt(down.position)
    val isLiftable = !isHandle && bedToDrag == null && handlers.lift.isOnLiftable(down.position)
    val canLongPress = bedToDrag == null && !isHandle && !isLiftable
    val settle = if (canLongPress) {
        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { awaitSlopOrRelease() }
    } else {
        awaitSlopOrRelease()
    }
    when (settle) {
        null -> hold(down, handlers)

        // A tap on a handle does nothing: it is there to be dragged.
        Settled.Released -> if (!isHandle) {
            if (handlers.isOpenGround(down.position)) return tapOrDragZoom(down.position, handlers)
            handlers.onTap(down.position)
        }

        is Settled.Moved -> when {
            isHandle && !settle.isPinch -> resize(down, settle.position, handlers)

            bedToDrag != null -> dragBed(bedToDrag, down, handlers)

            isLiftable && !settle.isPinch -> {
                handlers.lift.onStart(down.position)
                carry(down, settle.position, handlers)
            }

            else -> transform(handlers)
        }
    }
    return null
}

private suspend fun AwaitPointerEventScope.hold(down: PointerInputChange, handlers: YardGestureHandlers) {
    when (val held = handlers.onLongPress(down.position)) {
        is YardHold.Bed -> dragBed(held.bedId, down, handlers)

        YardHold.Planting -> carry(down, down.position, handlers)

        YardHold.Taken -> do {
            val event = awaitPointerEvent()
            event.changes.consumeMoves()
        } while (event.changes.any { it.pressed })

        // Holding on empty yard picks nothing up, and the touch carries on as a pan.
        YardHold.Nothing -> transform(handlers)
    }
}

/** Follows the first finger from a handle. A second finger drops the resize, and the touch pans and pinches. */
private suspend fun AwaitPointerEventScope.resize(
    down: PointerInputChange,
    position: Offset,
    handlers: YardGestureHandlers,
) {
    handlers.resize.onStart(down.position)
    handlers.resize.onResize(position)
    do {
        val event = awaitPointerEvent()
        if (event.changes.count { it.pressed } >= 2) {
            handlers.resize.onCancel()
            transform(handlers)
            return
        }
        val finger = event.changes.firstOrNull { it.id == down.id } ?: break
        handlers.resize.onResize(finger.position)
        event.changes.consumeMoves()
    } while (event.changes.any { it.pressed })
    handlers.resize.onEnd()
}

/** Follows the first finger with a lifted planting. A second finger puts it back, and the touch pans and pinches. */
private suspend fun AwaitPointerEventScope.carry(
    down: PointerInputChange,
    position: Offset,
    handlers: YardGestureHandlers,
) {
    handlers.lift.onMove(position)
    do {
        val event = awaitPointerEvent()
        if (event.changes.count { it.pressed } >= 2) {
            handlers.lift.onCancel()
            transform(handlers)
            return
        }
        val finger = event.changes.firstOrNull { it.id == down.id } ?: break
        handlers.lift.onMove(finger.position)
        event.changes.consumeMoves()
    } while (event.changes.any { it.pressed })
    handlers.lift.onDrop()
}

/**
 * After a tap at [first] on open ground, waits for the double-tap window. A second touch near it that moves
 * zooms about [first]; one that doesn't move does nothing. With no second touch the tap stands. A second touch
 * far away is its own touch, which is returned.
 */
private suspend fun AwaitPointerEventScope.tapOrDragZoom(
    first: Offset,
    handlers: YardGestureHandlers,
): PointerInputChange? {
    val second = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
        awaitFirstDown(requireUnconsumed = false)
    }
    if (second == null) {
        handlers.onTap(first)
        return null
    }
    if ((second.position - first).getDistance() > DoubleTapSlop.toPx()) {
        handlers.onTap(first)
        return second
    }
    val pixelsPerDoubling = DragZoomDistancePerDoubling.toPx()
    var isZooming = false
    do {
        val event = awaitPointerEvent()
        val finger = event.changes.firstOrNull { it.id == second.id } ?: break
        if (!isZooming && abs(finger.position.y - second.position.y) > viewConfiguration.touchSlop) isZooming = true
        if (isZooming) {
            val factor = dragZoomFactor(finger.position.y - finger.previousPosition.y, pixelsPerDoubling)
            handlers.onTransform(first, Offset.Zero, factor)
        }
        event.changes.consumeMoves()
    } while (event.changes.any { it.pressed })
    return null
}

private sealed interface Settled {
    data object Released : Settled

    class Moved(val position: Offset, val isPinch: Boolean) : Settled
}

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
            return Settled.Moved(event.changes.first().position, isPinch = event.changes.size > 1)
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
