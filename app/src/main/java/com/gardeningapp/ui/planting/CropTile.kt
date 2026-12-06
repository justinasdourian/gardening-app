package com.gardeningapp.ui.planting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.CropInitialTextStyle
import com.gardeningapp.ui.theme.CropTint
import com.gardeningapp.ui.theme.GardenTheme

private val PlannedOutlineWidth = 2.dp
private val PlannedDashLength = 6.dp
private val PlannedGapLength = 4.dp

/**
 * A crop's initial on its tint. A planned planting shows a dashed outline on the page
 * background instead, so it reads as "not in the ground yet".
 */
@Composable
fun CropTile(cropName: String, tint: CropTint, isPlanned: Boolean, cornerRadius: Dp, modifier: Modifier = Modifier) {
    val background = if (isPlanned) MaterialTheme.colorScheme.background else tint.container
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(background)
            .then(if (isPlanned) Modifier.dashedOutline(tint.content, cornerRadius) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = cropInitial(cropName), color = tint.content, style = CropInitialTextStyle)
    }
}

private fun Modifier.dashedOutline(color: Color, cornerRadius: Dp): Modifier = drawBehind {
    val stroke = PlannedOutlineWidth.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(cornerRadius.toPx()),
        style = Stroke(
            width = stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(PlannedDashLength.toPx(), PlannedGapLength.toPx())),
        ),
    )
}

@Preview
@Composable
private fun CropTilePreview() {
    GardenTheme {
        CropTile(
            cropName = "Garlic",
            tint = GardenTheme.colors.cropTint(1),
            isPlanned = false,
            cornerRadius = 12.dp,
            modifier = Modifier.size(56.dp),
        )
    }
}

@Preview
@Composable
private fun PlannedCropTilePreview() {
    GardenTheme {
        CropTile(
            cropName = "Peas",
            tint = GardenTheme.colors.cropTint(8),
            isPlanned = true,
            cornerRadius = 12.dp,
            modifier = Modifier.size(56.dp),
        )
    }
}
