package com.gardeningapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.CropPalette
import com.gardeningapp.ui.theme.GardenTheme

private const val GRID = 24f
private const val HANDLE_WIDTH = 2.2f
private const val OUTLINE_WIDTH = 2f

private val DefaultSide = 18.dp

private val Handle by lazy { path("M5.5 11C5.5 1.5 18.5 1.5 18.5 11") }
private val Body by lazy { path("M3.8 13.5h16.4l-2 7.3a1.2 1.2 0 0 1-1.2.9H7a1.2 1.2 0 0 1-1.2-.9z") }
private val Rim by lazy { path("M2.5 10.5h19v3h-19z") }

private val HandleStroke by lazy { cropStroke(HANDLE_WIDTH) }
private val OutlineStroke: Stroke by lazy { cropStroke(OUTLINE_WIDTH) }

private fun path(data: String) = PathParser().parsePathString(data).toPath()

/** Draws the harvest basket in a square [side] pixels on a side at [topLeft]. */
fun DrawScope.drawBasket(topLeft: Offset, side: Float) {
    withTransform({
        translate(topLeft.x, topLeft.y)
        scale(side / GRID, side / GRID, pivot = Offset.Zero)
    }) {
        drawPath(Handle, CropPalette.Line, style = HandleStroke)
        for (part in listOf(Body, Rim)) {
            drawPath(part, CropPalette.Basket)
            drawPath(part, CropPalette.Line, style = OutlineStroke)
        }
    }
}

/** The mark of a planting she's harvesting. Decorative: the words beside it say the same. */
@Composable
fun HarvestBasket(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(DefaultSide)) { drawBasket(Offset.Zero, size.minDimension) }
}

@Preview(showBackground = true)
@Composable
private fun HarvestBasketPreview() {
    GardenTheme { HarvestBasket() }
}
