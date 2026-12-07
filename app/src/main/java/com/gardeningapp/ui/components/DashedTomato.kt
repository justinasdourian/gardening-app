package com.gardeningapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme

private val TomatoSize = 88.dp

// The canvas draws the tomato on an 88 by 88 grid.
private const val GRID = 88f
private const val FRUIT_X = 44f
private const val FRUIT_Y = 50f
private const val FRUIT_RADIUS = 26f
private const val OUTLINE_WIDTH = 3f
private const val DASH = 6f
private const val GAP = 5f
private const val LEAVES_PATH = "M44 24l4 9 10-2-7 7 5 9-10-4-2 10-2-10-10 4 5-9-7-7 10 2z"

/** The picture for an empty state: a tomato not yet grown, as a dashed outline under its leaves. Decoration only. */
@Composable
fun DashedTomato(modifier: Modifier = Modifier) {
    val outline = GardenTheme.colors.roma
    val leaf = GardenTheme.colors.greenZebra
    val leaves = remember { PathParser().parsePathString(LEAVES_PATH).toPath() }
    Canvas(modifier = modifier.size(TomatoSize)) {
        scale(size.width / GRID, pivot = Offset.Zero) {
            drawCircle(
                color = outline,
                radius = FRUIT_RADIUS,
                center = Offset(FRUIT_X, FRUIT_Y),
                style = Stroke(OUTLINE_WIDTH, pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH, GAP))),
            )
            drawPath(leaves, leaf)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DashedTomatoPreview() {
    GardenTheme { DashedTomato() }
}
