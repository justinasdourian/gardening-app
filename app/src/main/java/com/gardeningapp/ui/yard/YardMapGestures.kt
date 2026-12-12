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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardRect
import com.gardeningapp.ui.planting.Square
import com.gardeningapp.ui.theme.GardenColors
import com.gardeningapp.ui.theme.GardenTheme
import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Stands for the outline of the bed being added in the gesture handlers, which otherwise deal in bed ids. */
private const val NEW_BED_ID = -1L

@Composable
internal fun rememberGestureHandlers(
    beds: List<Bed>,
    mode: YardMode,
    viewport: YardViewport,
    onSquareClick: (Square) -> Unit,
    editCallbacks: BedEditCallbacks,
): YardGestureHandlers {
    val currentBeds by rememberUpdatedState(beds)
    val currentMode by rememberUpdatedState(mode)
    val currentClick by rememberUpdatedState(onSquareClick)
    val currentEdit by rememberUpdatedState(editCallbacks)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val tagLineHeight = bedNameStyle().lineHeight
    val tagWidthsOf = rememberTagWidths()
    return remember(viewport, density, tagLineHeight, tagWidthsOf) {
        val iconZoom = with(density) { CropIconMinSquare.toPx() }
        val sizes =
            with(density) { TouchSizes(tagReach(tagLineHeight), MinFramePadding.toPx()) }
        fun touchAt(point: Offset): YardTouch? {
            val editedId = (currentMode as? YardMode.Editing)?.bedId
            val widths = tagWidthsOf(currentBeds, viewport.zoom, editedId)
            return findTouch(currentBeds, YardView(viewport.zoom, viewport.offset), point, sizes, widths, editedId)
        }
        var lastSnap: BedPlacement? = null
        // Where a drag of the new bed's outline began, which is where it was when the finger went down.
        var newBedOrigin: BedPlacement? = null
        var pendingNewBedOrigin: BedPlacement? = null

        fun view() = YardView(viewport.zoom, viewport.offset)

        fun isOverOutline(point: Offset): Boolean = (currentMode as? YardMode.Adding)?.let {
            isOverFootprint(it.footprint, view(), point, sizes.minFramePadding)
        } == true

        fun startAddingAt(point: Offset, adding: YardMode.Adding?): Long? {
            val feet = view().toYard(point)
            val cell = YardCell(floor(feet.x).toInt(), floor(feet.y).toInt())
            val rows = adding?.rowCount ?: YardMode.Adding.DEFAULT_ROWS
            val columns = adding?.columnCount ?: YardMode.Adding.DEFAULT_COLUMNS
            pendingNewBedOrigin = YardMode.Adding.centeredOn(cell, rows, columns)
            currentEdit.onStartAdding(cell)
            // At the bed limit the view model says so instead, and the touch carries on as a pan.
            if (currentBeds.size >= GardenRepository.MAX_BEDS) return null
            return NEW_BED_ID
        }

        fun dragOrigin(bedId: Long): BedPlacement? = when {
            bedId != NEW_BED_ID -> currentBeds.firstOrNull { it.id == bedId }?.placement
            else -> newBedOrigin
        }

        YardGestureHandlers(
            onTap = { point ->
                val touch = touchAt(point)
                when {
                    currentMode is YardMode.Adding -> if (!isOverOutline(point)) currentEdit.onCancelAdding()

                    touch == null -> if (currentMode is YardMode.Editing) currentEdit.onFinishEditing()

                    touch is YardTouch.Tag || currentMode is YardMode.Editing -> currentEdit.onEditBed(touch.bed.id)

                    // A bed that can't get any bigger on screen, such as a tall one in landscape, opens its square.
                    viewport.zoom < iconZoom && viewport.canZoomIn(touch.bed.footprint) ->
                        scope.launch { viewport.animateToFit(touch.bed.footprint) }

                    else -> (touch as YardTouch.Square).let {
                        currentClick(Square(it.bed.id, it.square.row, it.square.column))
                    }
                }
            },
            onTransform = viewport::transformBy,
            isOpenGround = { point -> touchAt(point) == null && !isOverOutline(point) },
            bedToDragAt = { point ->
                val editing = currentMode as? YardMode.Editing
                val bed = currentBeds.firstOrNull { it.id == editing?.bedId }
                when {
                    isOverOutline(point) -> NEW_BED_ID
                    else -> bed?.takeIf { isOverBed(it, view(), point, sizes.minFramePadding) }?.id
                }
            },
            onLongPress = { point ->
                val touch = touchAt(point)
                val adding = currentMode as? YardMode.Adding
                when {
                    touch != null -> touch.bed.id.also(currentEdit.onEditBed)
                    currentMode is YardMode.Garden || adding != null -> startAddingAt(point, adding)
                    else -> null
                }
            },
            onBedDrag = { bedId, delta ->
                if (delta == Offset.Zero && bedId == NEW_BED_ID) {
                    newBedOrigin = pendingNewBedOrigin ?: (currentMode as? YardMode.Adding)?.placement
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
                        if (bedId ==
                            NEW_BED_ID
                        ) {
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
        )
    }
}
