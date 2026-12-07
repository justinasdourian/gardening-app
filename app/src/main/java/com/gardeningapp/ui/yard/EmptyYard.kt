package com.gardeningapp.ui.yard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.theme.CropPalette
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val IllustrationWidth = 88.dp
private val IllustrationHeight = 56.dp
private val IllustrationFrame = 4.dp
private val IllustrationGap = 3.dp
private val IllustrationCorner = 3.dp
private const val ILLUSTRATION_COLUMNS = 4
private const val ILLUSTRATION_ROWS = 2

/** Shown on a new install: a yard with no beds, and the way to add the first one. */
@Composable
fun EmptyYard(onAddBedClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.ExtraLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            BedIllustration()
            Text(text = stringResource(R.string.yard_empty_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.yard_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onAddBedClick, modifier = Modifier.padding(top = Spacing.Small)) {
                Icon(YardIcons.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Small))
                Text(stringResource(R.string.yard_empty_action))
            }
        }
    }
}

/** A tiny bed with two planted squares, drawn from the same colors as the real thing. */
@Composable
private fun BedIllustration() {
    val colors = GardenTheme.colors
    Canvas(modifier = Modifier.size(IllustrationWidth, IllustrationHeight)) {
        drawRoundRect(colors.bedFrame, cornerRadius = CornerRadius(IllustrationCorner.toPx() * 2))
        val frame = IllustrationFrame.toPx()
        val gap = IllustrationGap.toPx()
        val cell = Size(
            (size.width - 2 * frame - gap * (ILLUSTRATION_COLUMNS - 1)) / ILLUSTRATION_COLUMNS,
            (size.height - 2 * frame - gap * (ILLUSTRATION_ROWS - 1)) / ILLUSTRATION_ROWS,
        )
        for (row in 0 until ILLUSTRATION_ROWS) {
            for (column in 0 until ILLUSTRATION_COLUMNS) {
                val planted = when (row to column) {
                    0 to 2 -> CropPalette.TomatoWash
                    1 to 1 -> CropPalette.LettuceWash
                    else -> colors.soil
                }
                drawRoundRect(
                    color = planted,
                    topLeft = Offset(frame + column * (cell.width + gap), frame + row * (cell.height + gap)),
                    size = cell,
                    cornerRadius = CornerRadius(IllustrationCorner.toPx()),
                )
            }
        }
    }
}

@Preview
@Composable
private fun EmptyYardPreview() {
    GardenTheme { EmptyYard(onAddBedClick = {}) }
}
