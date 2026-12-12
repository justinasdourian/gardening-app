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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.components.CropArt
import com.gardeningapp.ui.components.sealLetter
import com.gardeningapp.ui.planting.isPlanned
import com.gardeningapp.ui.theme.GardenTheme
import java.time.LocalDate

/** Enough cached text layouts for the seal letters and a few names, so panning never re-measures. */
private const val TEXT_CACHE_SIZE = 64
private const val TAG_BACKGROUND_ALPHA = 0.9f
private const val BLOCKED_ALPHA = 0.7f

/**
 * One bed, drawn on a single canvas whatever its size, so the map stays about 20 nodes instead of up to 2,000.
 * It fills the space its parent gives it, which is the bed's footprint at the current zoom. The frame is drawn by
 * the parent, outside that space, and the name tag hangs above the frame.
 */
@Composable
internal fun YardBed(
    bed: Bed,
    plantings: Map<BedSquare, Planting>,
    today: LocalDate,
    selectedSquare: BedSquare?,
    emphasis: BedEmphasis,
    tagWidth: () -> Float,
    modifier: Modifier = Modifier,
    arrival: () -> Arrival? = { null },
) {
    val textMeasurer = rememberTextMeasurer(cacheSize = TEXT_CACHE_SIZE)
    val colors = GardenTheme.colors
    val sealWash = MaterialTheme.colorScheme.surfaceContainer
    val plannedMark = MaterialTheme.colorScheme.onSurfaceVariant
    val cropOutline = MaterialTheme.colorScheme.error
    val sealStyle = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
    val paint = remember(colors, sealWash, plannedMark, cropOutline, textMeasurer, sealStyle) {
        BedPaint(colors, sealWash, plannedMark, cropOutline, textMeasurer, sealStyle)
    }
    val crops = remember(plantings, today) {
        plantings.mapValues { (_, planting) ->
            SquareCrop(CropArt.forName(planting.cropName), sealLetter(planting.cropName), planting.isPlanned(today))
        }
    }
    val isSelected = emphasis == BedEmphasis.Selected || emphasis == BedEmphasis.Blocked
    val tagStyle = bedNameStyle()
    val outlineColor = if (emphasis == BedEmphasis.Blocked) MaterialTheme.colorScheme.error else colors.selectedSquare
    val tagBackground = colors.mapBackground.copy(alpha = TAG_BACKGROUND_ALPHA)
    val description = pluralStringResource(
        R.plurals.yard_bed_description,
        plantings.size,
        bed.name,
        bed.columnCount,
        bed.rowCount,
        plantings.size,
    )
    Spacer(
        modifier = modifier
            .semantics { contentDescription = description }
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
                drawBed(bed, crops, selectedSquare, paint, outlineCrops, arrival())
                if (isSelected) drawBedOutline(outlineColor, frame)
                translate(top = -frame) {
                    drawBedNameTag(bed.name, tagWidth(), textMeasurer, tagStyle, tagBackground, colors.calyx)
                }
            },
    )
}

/** Bed names, which the map also needs for the height of the tags it takes touches on. */
@Composable
internal fun bedNameStyle(): TextStyle = MaterialTheme.typography.labelLarge.copy(
    color = MaterialTheme.colorScheme.onSurface,
    fontWeight = FontWeight.Bold,
)
