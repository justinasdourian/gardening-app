package com.gardeningapp.ui.yard

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.components.CropDrawings
import com.gardeningapp.ui.components.PlantingLook
import com.gardeningapp.ui.components.SownGround
import com.gardeningapp.ui.components.drawPlanting
import com.gardeningapp.ui.components.rememberPlantingPaint
import com.gardeningapp.ui.theme.GardenTheme

/** How near on screen a side of the map a lifted planting scrolls it, and how far each frame. */
private val ScrollEdge = 32.dp
private val ScrollStep = 8.dp

private val LiftShadowDrop = 6.dp
private val LiftCorner = 3.dp
private val LiftStroke = 2.dp
private val BlockedStroke = 3.dp
private val GhostDash = 6.dp

private const val SLIDE_BACK_MILLIS = 300
private const val SHADOW_ALPHA = 0.3f
private const val GHOST_ALPHA = 0.55f
private const val BLOCKED_WASH_ALPHA = 0.18f
private const val DRAFT_WASH_ALPHA = 0.14f

/**
 * The lift under way, if any, and what it does while held: the map scrolls when it nears an edge, and a drop that
 * can't take slides back, or jumps with [isReducedMotion].
 */
@Composable
internal fun rememberLiftSession(
    state: YardUiState,
    viewport: YardViewport,
    callbacks: PlantingMapCallbacks,
    isReducedMotion: Boolean,
): LiftSession {
    val current by rememberUpdatedState(state)
    val currentCallbacks by rememberUpdatedState(callbacks)
    val density = LocalDensity.current
    val slop = LocalViewConfiguration.current.touchSlop
    val session = remember(viewport, density, slop) {
        LiftSession(
            viewport = viewport,
            magnetPx = with(density) { MagnetReach.toPx() },
            slopPx = slop,
            beds = { current.beds },
            othersIn = { bedId, exceptId ->
                current.plantings[bedId].orEmpty().filter { it.id != exceptId }.map { it.area }
            },
            onDrop = { target, bed, area ->
                val id = target.plantingId
                if (id == null) {
                    currentCallbacks.onMoveNew(bed.id, area)
                } else {
                    currentCallbacks.onMove(id, bed.id, area)
                }
            },
            onBlocked = { currentCallbacks.onDropBlocked() },
        )
    }
    ScrollAtEdges(session, viewport)
    SlideBackWhenReturning(session, isReducedMotion)
    return session
}

@Composable
private fun ScrollAtEdges(session: LiftSession, viewport: YardViewport) {
    val (edge, step) = with(LocalDensity.current) { ScrollEdge.toPx() to ScrollStep.toPx() }
    fun pan() = if (session.isDragging) edgeScroll(session.finger, viewport.size, edge, step) else Offset.Zero
    val isScrolling by remember(session, viewport, edge, step) { derivedStateOf { pan() != Offset.Zero } }
    LaunchedEffect(isScrolling) {
        while (isScrolling) {
            withFrameNanos {}
            println("DIAG edge ${session.finger} ${viewport.size} ${viewport.offset}")
            viewport.transformBy(Offset.Zero, pan(), 1f)
            session.refresh()
        }
    }
}

@Composable
private fun SlideBackWhenReturning(session: LiftSession, isReducedMotion: Boolean) {
    val isReturning = session.lift?.isReturning == true
    LaunchedEffect(isReturning) {
        if (!isReturning) return@LaunchedEffect
        if (!isReducedMotion) {
            animate(0f, 1f, animationSpec = tween(SLIDE_BACK_MILLIS)) { progress, _ -> session.slide = progress }
        }
        session.land()
    }
}

/**
 * A lifted planting over everything else, with a dashed ghost where it came from and a red tint where it can't drop.
 * A new planting has no crop yet, so only its outline moves.
 */
@Composable
internal fun LiftedPlanting(
    state: YardUiState,
    lift: Lift,
    session: LiftSession,
    viewport: YardViewport,
    modifier: Modifier = Modifier,
) {
    val paint = rememberPlantingPaint()
    val colors = GardenTheme.colors
    val blocked = MaterialTheme.colorScheme.error
    val drawings = CropDrawings.get()
    val planting = lift.target.plantingId?.let(state::plantingById)
    val look = remember(planting, drawings) { planting?.let { PlantingLook(it, drawings) } }
    Spacer(
        modifier = modifier.fillMaxSize().drawBehind {
            val box = session.box()?.let(viewport::pixelsOf) ?: return@drawBehind
            drawGhost(viewport.pixelsOf(lift.target.bed, lift.target.area), colors.selectedSquare)
            if (look == null) {
                drawLiftedOutline(box, colors.selectedSquare, blocked, lift.fits)
            } else {
                val corner = CornerRadius(LiftCorner.toPx())
                val shadow = box.translate(0f, LiftShadowDrop.toPx())
                drawRoundRect(colors.selectedSquare.copy(SHADOW_ALPHA), shadow.topLeft, shadow.size, corner)
                drawRoundRect(colors.soil, box.topLeft, box.size, corner)
                val ground = SownGround(lift.bed ?: lift.target.bed, lift.area)
                drawPlanting(look, box.topLeft, box.size, paint, viewport.zoom, ground)
                if (!lift.fits) drawRoundRect(blocked.copy(BLOCKED_WASH_ALPHA), box.topLeft, box.size, corner)
                drawAreaOutline(box.topLeft, box.size, if (lift.fits) colors.selectedSquare else blocked)
            }
        },
    )
}

/** Where [yard], a box in feet, is on screen. */
internal fun YardViewport.pixelsOf(yard: Rect): Rect = Rect(offset + yard.topLeft * zoom, yard.size * zoom)

private fun DrawScope.drawGhost(rect: Rect, color: Color) {
    val dash = GhostDash.toPx()
    drawRoundRect(
        color = color.copy(GHOST_ALPHA),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(LiftCorner.toPx()),
        style = Stroke(LiftStroke.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
    )
}

/** A new planting on the move: dashed like it was, or solid red where it can't go. */
private fun DrawScope.drawLiftedOutline(rect: Rect, color: Color, blocked: Color, fits: Boolean) {
    val corner = CornerRadius(LiftCorner.toPx())
    val tint = if (fits) color.copy(DRAFT_WASH_ALPHA) else blocked.copy(BLOCKED_WASH_ALPHA)
    val dash = GhostDash.toPx()
    drawRoundRect(tint, rect.topLeft, rect.size, corner)
    drawRoundRect(
        color = if (fits) color else blocked,
        topLeft = rect.topLeft,
        size = Size(rect.width, rect.height),
        cornerRadius = corner,
        style = if (fits) {
            Stroke(LiftStroke.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
        } else {
            Stroke(BlockedStroke.toPx())
        },
    )
}
