package com.gardeningapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

/** The tile's side for each unit of icon side, so the wash shows around the drawing. */
private const val TILE_PER_ICON = 1.25f
private const val CORNER_PER_TILE = 0.25f
private const val PREVIEW_COLUMNS = 5

private val PreviewCrops = listOf(
    "Tomato" to null,
    "Pepper" to null,
    "Pepper" to "Jalapeño",
    "Lantana" to null,
    "Alyssum" to null,
    "Nasturtium" to null,
    "Zinnia" to null,
    "Dahlia" to null,
    "Corn" to null,
    "Hosta" to null,
)

/** Icons smaller than this drop their inner lines and highlights. */
private val DetailMinSize = 28.dp

/**
 * A crop's drawing on its wash, or on bare soil as a dashed sketch while it is only planned. The [variety] picks
 * among the crop's drawings; null shows the plain crop. [size] is the drawing's side; the tile around it is a little larger. Decorative: the crop's name is always beside it.
 */
@Composable
fun CropIcon(cropName: String, variety: String?, isPlanned: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val drawings = CropDrawings.get(LocalContext.current)
    val art = remember(drawings, cropName, variety) { drawings.find(cropName, variety) }
    val soil = GardenTheme.colors.soil
    val textMeasurer = rememberTextMeasurer()
    val letterStyle = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
    val background = when {
        isPlanned -> soil
        else -> art?.wash ?: MaterialTheme.colorScheme.surfaceContainer
    }
    val tile = size * TILE_PER_ICON
    Canvas(modifier = modifier.size(tile).background(background, RoundedCornerShape(tile * CORNER_PER_TILE))) {
        val side = size.toPx()
        val topLeft = Offset((this.size.width - side) / 2, (this.size.height - side) / 2)
        val showDetail = size >= DetailMinSize
        if (art != null) {
            drawCrop(art, topLeft, side, isPlanned, showDetail, soil)
        } else {
            drawSeal(sealLetter(cropName), topLeft, side, isPlanned, showDetail, textMeasurer, letterStyle)
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun CropIconPreview() {
    GardenTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            for (row in PreviewCrops.chunked(PREVIEW_COLUMNS)) {
                for (isPlanned in listOf(false, true)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                        for ((name, variety) in row) CropIcon(name, variety, isPlanned, 44.dp)
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun CropIconSizesPreview() {
    GardenTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            for (isPlanned in listOf(false, true)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                    for (size in listOf(24.dp, 32.dp, 44.dp, 72.dp)) CropIcon("Tomato", null, isPlanned, size)
                    for (size in listOf(24.dp, 32.dp, 44.dp, 72.dp)) CropIcon("Hosta", null, isPlanned, size)
                }
            }
        }
    }
}
