package com.gardeningapp.ui.yard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardRect
import com.gardeningapp.ui.theme.GardenColors
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate

/** Stands for the outline of the bed being added in the gesture handlers, which otherwise deal in bed ids. */
private const val NEW_BED_ID = -1L

/** Below this many dp a foot a bed's ground is too small to aim at, so a tap on it zooms to the bed instead. */
internal val CloseUpZoom = 28.dp

/** How close to a planting a touch must be to count for it: a comfortable fingertip. */
internal val TouchTarget = 48.dp

/** How near on screen an edge must be to a neighbor's or the bed's to snap flush to it, at every zoom. */
internal val MagnetReach = 18.dp

/** The resize under way, if any, and where a finished one goes. */
@Composable
internal fun rememberAreaDrag(
    state: YardUiState,
    viewport: YardViewport,
    callbacks: PlantingMapCallbacks,
): AreaDragSession {
    val current by rememberUpdatedState(state)
    val currentCallbacks by rememberUpdatedState(callbacks)
    val density = LocalDensity.current
    return remember(viewport, density) {
        val sizes = with(density) { ResizeSizes(handlePx = TouchTarget.toPx(), magnetPx = MagnetReach.toPx()) }
        AreaDragSession(viewport, sizes, { current.resizeTarget() }) { target, area ->
            val id = target.plantingId
            if (id == null) currentCallbacks.onResizeNew(area) else currentCallbacks.onResize(id, area)
        }
    }
}

/** The selected or new planting, as something to lift. */
private fun YardUiState.liftTarget(): LiftTarget? {
    val new = newPlanting
    val planting = selected
    val bed = bedById(new?.bedId ?: planting?.bedId ?: return null) ?: return null
    val area = new?.area ?: planting?.area ?: return null
    return LiftTarget(planting?.id.takeIf { new == null }, bed, area)
}

/** The planting with handles: the selected one, or the new one. */
private fun YardUiState.resizeTarget(): ResizeTarget? {
    val new = newPlanting
    val planting = selected
    val bed = bedById(new?.bedId ?: planting?.bedId ?: return null) ?: return null
    val others = plantings[bed.id].orEmpty().filter { it.id != planting?.id }.map { it.area }
    val area = new?.area ?: planting?.area ?: return null
    return ResizeTarget(planting?.id, bed, area, others)
}

@Composable
internal fun rememberGestureHandlers(
    state: YardUiState,
    viewport: YardViewport,
    editCallbacks: BedEditCallbacks,
    plantingCallbacks: PlantingMapCallbacks,
    areaDrag: AreaDragSession,
    liftSession: LiftSession,
    onZoomBed: (Bed) -> Unit,
): YardGestureHandlers {
    val currentState by rememberUpdatedState(state)
    val currentEdit by rememberUpdatedState(editCallbacks)
    val currentPlanting by rememberUpdatedState(plantingCallbacks)
    val currentZoomBed by rememberUpdatedState(onZoomBed)
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val tagLineHeight = bedNameStyle().lineHeight
    val tagWidthsOf = rememberTagWidths()
    return remember(viewport, density, tagLineHeight, tagWidthsOf, areaDrag, liftSession, haptics) {
        val sizes =
            with(density) { TouchSizes(tagReach(tagLineHeight), MinFramePadding.toPx()) }
        val closeUp = with(density) { CloseUpZoom.toPx() }
        val targetPx = with(density) { TouchTarget.toPx() }
        val magnetPx = with(density) { MagnetReach.toPx() }
        fun mode() = currentState.mode
        fun beds() = currentState.beds
        fun touchAt(point: Offset): YardTouch? {
            val editedId = (mode() as? YardMode.Editing)?.bedId
            val widths = tagWidthsOf(beds(), viewport.zoom, editedId)
            return findTouch(beds(), YardView(viewport.zoom, viewport.offset), point, sizes, widths, editedId)
        }
        var lastSnap: BedPlacement? = null
        // Where a drag of the new bed's outline began, which is where it was when the finger went down.
        var newBedOrigin: BedPlacement? = null
        var pendingNewBedOrigin: BedPlacement? = null

        fun view() = YardView(viewport.zoom, viewport.offset)

        fun isOverOutline(point: Offset): Boolean = (mode() as? YardMode.Adding)?.let {
            isOverFootprint(it.footprint, view(), point, sizes.minFramePadding)
        } == true

        fun startAddingAt(point: Offset, adding: YardMode.Adding?): YardHold {
            val feet = view().toYard(point)
            val cell = YardCell(floor(feet.x).toInt(), floor(feet.y).toInt())
            val rows = adding?.rowCount ?: YardMode.Adding.DEFAULT_ROWS
            val columns = adding?.columnCount ?: YardMode.Adding.DEFAULT_COLUMNS
            pendingNewBedOrigin = YardMode.Adding.centeredOn(cell, rows, columns)
            currentEdit.onStartAdding(cell)
            // At the bed limit the view model says so instead, and the touch carries on as a pan.
            if (beds().size >= GardenRepository.MAX_BEDS) return YardHold.Nothing
            return YardHold.Bed(NEW_BED_ID)
        }

        fun dragOrigin(bedId: Long): BedPlacement? = when {
            bedId != NEW_BED_ID -> beds().firstOrNull { it.id == bedId }?.placement
            else -> newBedOrigin
        }

        fun plantingAt(bed: Bed, point: Offset): Planting? {
            val plantings = currentState.plantings[bed.id].orEmpty()
            val hit = BedAreas.hit(
                viewport.bedPointAt(bed, point),
                plantings.map { it.area },
                viewport.unitsOf(targetPx),
            )
            return hit?.let { plantings[it] }
        }

        fun lift(point: Offset, target: LiftTarget) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            liftSession.start(point, target)
        }

        /** The selected or new planting, when [point] is inside it. */
        fun liftableAt(point: Offset): LiftTarget? = currentState.liftTarget()
            ?.takeIf { viewport.pixelsOf(it.bed, it.area).contains(point) }

        fun tap(point: Offset) {
            val touch = touchAt(point)
            val mode = mode()
            when {
                mode is YardMode.Adding -> if (!isOverOutline(point)) currentEdit.onCancelAdding()

                touch == null -> when (mode) {
                    is YardMode.Editing -> currentEdit.onFinishEditing()
                    is YardMode.PlantingSelected, is YardMode.NewPlanting -> currentPlanting.onDeselect()
                    else -> Unit
                }

                mode is YardMode.Editing -> currentEdit.onEditBed(touch.bed.id)

                touch is YardTouch.Tag || viewport.zoom < closeUp -> currentZoomBed(touch.bed)

                else -> currentPlanting.onTapGround(
                    touch.bed.id,
                    viewport.bedPointAt(touch.bed, point),
                    viewport.unitsOf(magnetPx),
                    viewport.unitsOf(targetPx),
                )
            }
        }

        fun hold(point: Offset): YardHold {
            val touch = touchAt(point)
            val mode = mode()
            val adding = mode as? YardMode.Adding
            return when {
                touch is YardTouch.Tag -> {
                    currentEdit.onEditBed(touch.bed.id)
                    YardHold.Bed(touch.bed.id)
                }

                touch != null -> {
                    val planting = plantingAt(touch.bed, point)
                    if (planting == null || adding != null || mode is YardMode.Editing) {
                        YardHold.Nothing
                    } else {
                        currentPlanting.onSelect(planting.id)
                        lift(point, LiftTarget(planting.id, touch.bed, planting.area))
                        YardHold.Planting
                    }
                }

                mode is YardMode.Editing || mode is YardMode.Highlight -> YardHold.Nothing

                else -> startAddingAt(point, adding)
            }
        }

        YardGestureHandlers(
            onTap = ::tap,
            onTransform = viewport::transformBy,
            isOpenGround = { point -> touchAt(point) == null && !isOverOutline(point) },
            bedToDragAt = { point ->
                val editing = mode() as? YardMode.Editing
                val bed = beds().firstOrNull { it.id == editing?.bedId }
                when {
                    isOverOutline(point) -> NEW_BED_ID
                    else -> bed?.takeIf { isOverBed(it, view(), point, sizes.minFramePadding) }?.id
                }
            },
            onLongPress = ::hold,
            onBedDrag = { bedId, delta ->
                if (delta == Offset.Zero && bedId == NEW_BED_ID) {
                    newBedOrigin = pendingNewBedOrigin ?: (mode() as? YardMode.Adding)?.placement
                    pendingNewBedOrigin = null
                }
                val origin = dragOrigin(bedId)
                if (origin != null) {
                    val snapped = origin.copy(
                        yardX = origin.yardX + (delta.x / viewport.zoom).roundToInt(),
                        yardY = origin.yardY + (delta.y / viewport.zoom).roundToInt(),
                    )
                    // Only a change of cell is worth telling the view model, which checks for overlaps.
                    if (snapped != lastSnap || delta == Offset.Zero) {
                        if (bedId == NEW_BED_ID) {
                            currentEdit.onMoveAdding(snapped)
                        } else {
                            currentEdit.onBedDrag(bedId, snapped)
                        }
                    }
                    lastSnap = snapped
                }
            },
            onBedDrop = { bedId ->
                lastSnap = null
                newBedOrigin = null
                if (bedId != NEW_BED_ID) currentEdit.onBedDrop()
            },
            resize = YardResizeHandlers(
                isOnHandle = areaDrag::isOnHandle,
                onStart = areaDrag::start,
                onResize = areaDrag::update,
                onEnd = areaDrag::finish,
                onCancel = areaDrag::cancel,
            ),
            lift = YardLiftHandlers(
                isOnLiftable = { liftableAt(it) != null },
                onStart = { point -> liftableAt(point)?.let { lift(point, it) } },
                onMove = liftSession::update,
                onDrop = liftSession::drop,
                onCancel = liftSession::cancel,
            ),
        )
    }
}
