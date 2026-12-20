package com.gardeningapp.ui.bed

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val DraftStroke = 2.dp
private val DraftDash = 8.dp
private val DraftCorner = 3.dp

/** How much of [color] tints the ground inside a draft. */
private const val DRAFT_WASH_ALPHA = 0.14f

/** Outlines the planting being drawn, or about to be added: a dashed edge on a light wash of [color]. */
internal fun DrawScope.drawDraftOutline(topLeft: Offset, size: Size, color: Color) {
    val stroke = DraftStroke.toPx()
    val corner = CornerRadius(DraftCorner.toPx())
    drawRoundRect(color.copy(alpha = DRAFT_WASH_ALPHA), topLeft, size, corner)
    drawRoundRect(
        color = color,
        topLeft = topLeft + Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = corner,
        style = Stroke(
            stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(DraftDash.toPx(), DraftDash.toPx())),
        ),
    )
}
