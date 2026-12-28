package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Bed
import com.gardeningapp.data.Planting
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.yard_bed_description
import com.gardeningapp.shared.resources.yard_zoom_to_bed
import com.gardeningapp.ui.components.CropDrawings
import com.gardeningapp.ui.components.PlantingLook
import com.gardeningapp.ui.components.rememberPlantingPaint
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Enough cached text layouts for the seal letters and a few names, so panning never re-measures. */
private const val TEXT_CACHE_SIZE = 64
internal const val TAG_BACKGROUND_ALPHA = 0.9f
private const val BLOCKED_ALPHA = 0.7f
private const val MAX_NAME_SCALE = 1.3f

/**
 * One bed, drawn on a single canvas whatever its size, so the map stays about 20 nodes instead of up to 2,000.
 * It fills the space its parent gives it, which is the bed's footprint at the current zoom. The frame is drawn by
 * the parent, outside that space, and the name tag hangs above the frame.
 */
@Composable
internal fun YardBed(
    bed: Bed,
    plantings: List<Planting>,
    emphasis: BedEmphasis,
    tagWidth: () -> Float,
    frameOf: () -> BedFrame,
    modifier: Modifier = Modifier,
    /** Set while the map is zoomed out, where a screen reader's action on a bed is to zoom to it. */
    onZoom: (() -> Unit)? = null,
) {
    val textMeasurer = rememberTextMeasurer(cacheSize = TEXT_CACHE_SIZE)
    val colors = GardenTheme.colors
    val cropOutline = MaterialTheme.colorScheme.error
    val artPaint = rememberPlantingPaint()
    val paint = remember(colors, cropOutline, artPaint) { BedPaint(colors, artPaint, cropOutline) }
    val drawings = CropDrawings.get()
    val drawn = remember(plantings, drawings) {
        plantings.map { DrawnPlanting(PlantingLook(it, drawings), it.area) }
    }
    val isSelected = emphasis == BedEmphasis.Selected || emphasis == BedEmphasis.Blocked
    val tagStyle = bedNameStyle()
    val outlineColor = if (emphasis == BedEmphasis.Blocked) MaterialTheme.colorScheme.error else colors.selectedSquare
    val tagBackground = colors.mapBackground.copy(alpha = TAG_BACKGROUND_ALPHA)
    val description = pluralStringResource(
        Res.plurals.yard_bed_description,
        plantings.size,
        bed.name,
        bed.columnCount,
        bed.rowCount,
        plantings.size,
    )
    val zoomLabel = stringResource(Res.string.yard_zoom_to_bed, bed.name)
    Spacer(
        modifier = modifier
            .semantics {
                contentDescription = description
                if (onZoom != null) {
                    onClick(zoomLabel) {
                        onZoom()
                        true
                    }
                }
            }
            .graphicsLayer {
                alpha = if (emphasis == BedEmphasis.Blocked) BLOCKED_ALPHA else 1f
                // The default would clip a faded bed to its footprint, cutting off the frame and name.
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .drawBehind {
                val zoom = size.width / bed.footprint.width
                val frame = framePadding(zoom, MinFramePadding.toPx())
                // The bed being edited is lifted above its neighbors, so it brings its own frame with it.
                if (isSelected) drawBedFrame(Offset.Zero, size, zoom, colors)
                val outlineCrops = emphasis == BedEmphasis.ClearCrops
                drawBed(bed, drawn, paint, frameOf(), outlineCrops)
                if (isSelected) drawBedOutline(outlineColor, frame)
                translate(top = -frame) {
                    drawBedNameTag(bed.name, tagWidth(), textMeasurer, tagStyle, tagBackground, colors.calyx)
                }
            },
    )
}

/** Bed names, which the map also needs for the height of the tags it takes touches on. */
@Composable
internal fun bedNameStyle(): TextStyle {
    val style = MaterialTheme.typography.labelLarge
    // The map's room doesn't grow with her text size, so names stop growing before they stop fitting.
    val (fontSize, lineHeight) = with(LocalDensity.current) {
        cappedAt(style.fontSize, MAX_NAME_SCALE) to cappedAt(style.lineHeight, MAX_NAME_SCALE)
    }
    return style.copy(
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        lineHeight = lineHeight,
    )
}

/** This size, but no more than [scale] times what it is at the default text size. */
private fun Density.cappedAt(size: TextUnit, scale: Float): TextUnit {
    val cap = (size.value * scale).dp
    return if (size.toDp() > cap) cap.toSp() else size
}
