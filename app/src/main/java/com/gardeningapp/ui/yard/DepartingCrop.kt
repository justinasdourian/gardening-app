package com.gardeningapp.ui.yard

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.util.lerp
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.ui.components.CropIcon

/** The icon's side for each foot of zoom, so its tile starts out about the size of the square it left. */
private const val ICON_PER_FOOT = 0.72f
private const val LIFT_PART = 0.35f
private const val LIFT_FEET = 0.5f
private const val LIFTED_SCALE = 1.15f
private const val LANDING_SCALE = 0.5f

/** Where the History tab is along the map's bottom edge: the middle of the right half. */
private const val HISTORY_TAB_X = 0.75f

/**
 * A just-cleared crop, lifting off its square and drifting toward the History tab, where it can be found. With
 * reduced motion it fades where it was.
 */
@Composable
internal fun DepartingCrop(motion: SquareMotion, viewport: YardViewport, modifier: Modifier = Modifier) {
    val change = motion.changes.cleared ?: return
    val bed = change.bed
    val square = change.square
    val cell = YardGeometry.squareToYardCell(bed.rowCount, bed.columnCount, bed.placement, square.row, square.column)
    val side = with(LocalDensity.current) { (viewport.zoom * ICON_PER_FOOT).toDp() }
    CropIcon(
        cropName = change.planting.cropName,
        isPlanned = false,
        size = side,
        modifier = modifier.graphicsLayer {
            val progress = motion.clearProgress()
            var center = viewport.offset + Offset(cell.x + 0.5f, cell.y + 0.5f) * viewport.zoom
            var scale = 1f
            var opacity = 1f - progress
            if (!motion.isReduced) {
                val lift = (progress / LIFT_PART).coerceAtMost(1f)
                val drift = ((progress - LIFT_PART) / (1 - LIFT_PART)).coerceAtLeast(0f)
                val lifted = center - Offset(0f, viewport.zoom * LIFT_FEET * lift)
                val tab = Offset(viewport.size.width * HISTORY_TAB_X, viewport.size.height.toFloat())
                center = lerp(lifted, tab, drift)
                scale = lerp(lerp(1f, LIFTED_SCALE, lift), LANDING_SCALE, drift)
                // Solid for most of the trip, so the eye can follow it down.
                opacity = 1f - drift * drift
            }
            translationX = center.x - size.width / 2
            translationY = center.y - size.height / 2
            scaleX = scale
            scaleY = scale
            alpha = opacity
        },
    )
}
