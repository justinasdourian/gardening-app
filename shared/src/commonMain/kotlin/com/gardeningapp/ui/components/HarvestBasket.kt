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
private const val BASKET_LIFT = -4f
private const val CUT_HANDLE_WIDTH = 4.2f
private const val LARGE_HANDLE_WIDTH = 2.6f
private const val HANDLE_STRIPE_WIDTH = 1.1f
private const val CUT_FRONT_WIDTH = 3.7f
private const val LARGE_OUTLINE_WIDTH = 1.3f

private val DefaultSide = 18.dp

private val Handle by lazy { path("M5.5 11C5.5 1.5 18.5 1.5 18.5 11") }
private val Body by lazy { path("M3.8 13.5h16.4l-2 7.3a1.2 1.2 0 0 1-1.2.9H7a1.2 1.2 0 0 1-1.2-.9z") }
private val Rim by lazy { path("M2.5 10.5h19v3h-19z") }

private val HandleStroke by lazy { cropStroke(HANDLE_WIDTH) }
private val OutlineStroke: Stroke by lazy { cropStroke(OUTLINE_WIDTH) }

private val CutHandleStroke by lazy { cropStroke(CUT_HANDLE_WIDTH) }
private val LargeHandleStroke by lazy { cropStroke(LARGE_HANDLE_WIDTH) }
private val HandleStripeStroke by lazy { cropStroke(HANDLE_STRIPE_WIDTH) }
private val CutFrontStroke by lazy { cropStroke(CUT_FRONT_WIDTH) }
private val LargeOutlineStroke by lazy { cropStroke(LARGE_OUTLINE_WIDTH) }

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

/**
 * The celebration basket's handle, in a square [side] pixels on a side. It is drawn apart from the front so crops
 * can sit between them. Both have the pale outline of the crops in them.
 */
fun DrawScope.drawBasketHandle(side: Float) {
    onBasketGrid(side) {
        drawPath(Handle, CropPalette.SealPaper, style = CutHandleStroke)
        drawPath(Handle, CropPalette.Line, style = LargeHandleStroke)
        drawPath(Handle, CropPalette.Basket, style = HandleStripeStroke)
    }
}

/** The celebration basket's body and rim, in the same square as [drawBasketHandle]. */
fun DrawScope.drawBasketFront(side: Float) {
    onBasketGrid(side) {
        for (part in listOf(Body, Rim)) drawPath(part, CropPalette.SealPaper, style = CutFrontStroke)
        for (part in listOf(Body, Rim)) {
            drawPath(part, CropPalette.Basket)
            drawPath(part, CropPalette.Line, style = LargeOutlineStroke)
        }
    }
}

/** The design lays the large basket's shapes at twice their size on the crop grid, a little high. */
private inline fun DrawScope.onBasketGrid(side: Float, draw: DrawScope.() -> Unit) {
    withTransform({
        scale(side / CropArt.GRID, side / CropArt.GRID, pivot = Offset.Zero)
        translate(0f, BASKET_LIFT)
        scale(2f, 2f, pivot = Offset.Zero)
    }) {
        draw()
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
