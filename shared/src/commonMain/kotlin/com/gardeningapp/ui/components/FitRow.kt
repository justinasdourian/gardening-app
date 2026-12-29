package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

/**
 * Buttons side by side, each as wide as its share of [weights] (equal when empty), or one under another at full
 * width when a label wouldn't fit its share on one line. [isStackReversed] puts the last one on top when stacked.
 */
@Composable
internal fun FitRow(
    spacing: Dp,
    modifier: Modifier = Modifier,
    weights: List<Float> = emptyList(),
    isStackReversed: Boolean = false,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val shares = measurables.indices.map { weights.getOrElse(it) { 1f } }
        val room = constraints.maxWidth - gap * (measurables.size - 1).coerceAtLeast(0)
        val widths = shares.map { (room * it / shares.sum()).roundToInt() }
        val fits = measurables.indices.all { measurables[it].maxIntrinsicWidth(constraints.maxHeight) <= widths[it] }
        if (fits) {
            val height = measurables.indices.maxOfOrNull { measurables[it].minIntrinsicHeight(widths[it]) } ?: 0
            val placeables = measurables.mapIndexed { index, measurable ->
                measurable.measure(Constraints.fixed(widths[index], height))
            }
            layout(constraints.maxWidth, height) {
                var x = 0
                placeables.forEach {
                    it.placeRelative(x, 0)
                    x += it.width + gap
                }
            }
        } else {
            val full = Constraints(minWidth = constraints.maxWidth, maxWidth = constraints.maxWidth)
            val placeables = measurables.map { it.measure(full) }
                .let { if (isStackReversed) it.reversed() else it }
            val height = placeables.sumOf { it.height } + gap * (placeables.size - 1).coerceAtLeast(0)
            layout(constraints.maxWidth, height) {
                var y = 0
                placeables.forEach {
                    it.placeRelative(0, y)
                    y += it.height + gap
                }
            }
        }
    }
}
