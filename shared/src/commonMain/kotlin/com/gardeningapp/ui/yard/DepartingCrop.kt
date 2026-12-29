package com.gardeningapp.ui.yard

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.util.lerp
import com.gardeningapp.data.Bed
import com.gardeningapp.ui.components.CropIcon

/** The icon's side for each foot of zoom, so its tile starts out about the size of the crop it left. */
private const val ICON_PER_FOOT = 0.72f
private val MaxIcon = 72.dp
private const val LIFT_PART = 0.35f
private const val LIFT_FEET = 0.5f
private const val LIFTED_SCALE = 1.15f
private const val LANDING_SCALE = 0.5f

/** Where the History tab is along the screen's bottom edge: the middle of the right half. */
private const val HISTORY_TAB_X = 0.75f

/**
 * A just-cleared crop, lifting off its planting in [bed] and drifting toward the History tab, where it can be found.
 * With reduced motion it fades where it was.
 */
@Composable
internal fun DepartingCrop(
    motion: PlantingMotion,
    viewport: YardViewport,
    bounds: IntSize,
    bed: Bed,
    modifier: Modifier = Modifier,
) {
    val cleared = motion.changes.cleared ?: return
    val side = with(LocalDensity.current) { min((viewport.zoom * ICON_PER_FOOT).toDp(), MaxIcon) }
    CropIcon(
        cropName = cleared.cropName,
        variety = cleared.variety,
        isPlanned = false,
        size = side,
        modifier = modifier.graphicsLayer {
            val progress = motion.clearProgress()
            var center = viewport.pixelsOf(bed, cleared.area).center
            var scale = 1f
            var opacity = 1f - progress
            if (!motion.isReduced) {
                val lift = (progress / LIFT_PART).coerceAtMost(1f)
                val drift = ((progress - LIFT_PART) / (1 - LIFT_PART)).coerceAtLeast(0f)
                val lifted = center - Offset(0f, viewport.zoom * LIFT_FEET * lift)
                val tab = Offset(bounds.width * HISTORY_TAB_X, bounds.height.toFloat())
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
