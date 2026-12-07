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

/** Icons smaller than this drop their inner lines and highlights. */
private val DetailMinSize = 28.dp

/**
 * A crop's drawing on its wash, or on bare soil as a dashed sketch while it is only planned. [size] is the
 * drawing's side; the tile around it is a little larger. Decorative: the crop's name is always beside it.
 */
@Composable
fun CropIcon(cropName: String, isPlanned: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val art = remember(cropName) { CropArt.forName(cropName) }
    val textMeasurer = rememberTextMeasurer()
    val letterStyle = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold)
    val background = when {
        isPlanned -> GardenTheme.colors.soil
        else -> art?.wash ?: MaterialTheme.colorScheme.surfaceContainer
    }
    val tile = size * TILE_PER_ICON
    Canvas(modifier = modifier.size(tile).background(background, RoundedCornerShape(tile * CORNER_PER_TILE))) {
        val side = size.toPx()
        val topLeft = Offset((this.size.width - side) / 2, (this.size.height - side) / 2)
        val showDetail = size >= DetailMinSize
        if (art != null) {
            drawCrop(art, topLeft, side, isPlanned, showDetail)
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
            val names = cropDrawings.map { it.name } + "Okra"
            for (row in names.chunked(PREVIEW_COLUMNS)) {
                for (isPlanned in listOf(false, true)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                        for (name in row) CropIcon(name, isPlanned, 44.dp)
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
                    for (size in listOf(24.dp, 32.dp, 44.dp, 72.dp)) CropIcon("Tomato", isPlanned, size)
                    for (size in listOf(24.dp, 32.dp, 44.dp, 72.dp)) CropIcon("Okra", isPlanned, size)
                }
            }
        }
    }
}
