package com.gardeningapp.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import com.gardeningapp.ui.theme.CropPalette

private const val SEAL_RADIUS = 17f
private const val SEAL_INNER_RADIUS = 13.5f
private const val SEAL_LINE = 2f
private const val SEAL_INNER_LINE = 1f
private const val SEAL_LETTER_SIZE = 20f

private val SealStroke by lazy { cropStroke(SEAL_LINE) }
private val SealPlannedStroke by lazy { cropStroke(SEAL_LINE, isDashed = true) }
private val SealInnerStroke by lazy { cropStroke(SEAL_INNER_LINE) }

/**
 * Draws [art] into the square of side [size] pixels at [topLeft]. A planned crop is a dashed Ink sketch with no
 * color: each filled shape is filled with [soil], the ground it stands on, so it hides the lines behind it, and there are
 * no highlights or color patches. [showDetail] is false for icons too small for inner lines and highlights.
 */
fun DrawScope.drawCrop(
    art: CropArt,
    topLeft: Offset,
    size: Float,
    isPlanned: Boolean,
    showDetail: Boolean,
    soil: Color,
) {
    onCropGrid(topLeft, size) {
        for (layer in art.layers) {
            if (!showDetail && layer.role != CropLayerRole.Body) continue
            if (isPlanned) {
                drawPlanned(layer, soil)
            } else {
                layer.fill?.let { drawPath(layer.path, it) }
                if (layer.hasLine) drawPath(layer.path, layer.line, style = layer.stroke)
            }
        }
    }
}

private fun DrawScope.drawPlanned(layer: CropLayer, soil: Color) {
    if (layer.role == CropLayerRole.Highlight || !layer.hasLine) return
    for (piece in layer.pieces) {
        // Filling an open line would close it into a patch that hides what is under it.
        if (layer.fill != null) drawPath(piece, soil)
        drawPath(piece, CropPalette.Line, style = layer.plannedStroke)
    }
}

/**
 * Draws the stamped seal of a crop with no drawing, in the same square [drawCrop] would fill. [letterStyle]
 * gives the letter's font; its size comes from [size].
 */
fun DrawScope.drawSeal(
    letter: String,
    topLeft: Offset,
    size: Float,
    isPlanned: Boolean,
    showDetail: Boolean,
    textMeasurer: TextMeasurer,
    letterStyle: TextStyle,
) {
    onCropGrid(topLeft, size) {
        val center = Offset(CropArt.GRID / 2, CropArt.GRID / 2)
        if (!isPlanned) drawCircle(CropPalette.SealPaper, SEAL_RADIUS, center)
        drawCircle(CropPalette.Line, SEAL_RADIUS, center, style = if (isPlanned) SealPlannedStroke else SealStroke)
        if (showDetail) drawCircle(CropPalette.Line, SEAL_INNER_RADIUS, center, style = SealInnerStroke)
    }
    // The letter is measured in screen pixels, outside the grid's scale, so it stays sharp at any size.
    val style = letterStyle.copy(
        color = CropPalette.Line,
        fontSize = (SEAL_LETTER_SIZE * size / CropArt.GRID).toSp(),
        lineHeight = (SEAL_LETTER_SIZE * size / CropArt.GRID).toSp(),
    )
    val layout = textMeasurer.measure(letter, style)
    drawText(layout, topLeft = topLeft + Offset((size - layout.size.width) / 2, (size - layout.size.height) / 2))
}

private inline fun DrawScope.onCropGrid(topLeft: Offset, size: Float, draw: DrawScope.() -> Unit) {
    withTransform({
        translate(topLeft.x, topLeft.y)
        scale(size / CropArt.GRID, size / CropArt.GRID, pivot = Offset.Zero)
    }) {
        draw()
    }
}
