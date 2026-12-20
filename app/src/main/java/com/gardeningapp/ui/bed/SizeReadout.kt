package com.gardeningapp.ui.bed

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.ui.planting.areaSizeText
import com.gardeningapp.ui.theme.Spacing
import kotlin.math.roundToInt

private val ReadoutGap = 8.dp

/**
 * The size of the rectangle being drawn, moved or resized, such as "28 × 44 in", centered above it, or below it when
 * there is no room above. Shows nothing while [area] is null. It follows [area] as the finger moves.
 */
@Composable
internal fun SizeReadout(area: () -> BedArea?, bed: Bed, viewport: BedViewport, modifier: Modifier = Modifier) {
    val current = area() ?: return
    Surface(
        modifier = modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            val box = viewport.pixelsOf(BedAreas.toView(current, bed))
            val gap = ReadoutGap.roundToPx()
            val above = box.top - placeable.height - gap
            val x = (box.center.x - placeable.width / 2f).coerceIn(
                0f,
                (constraints.maxWidth - placeable.width).toFloat(),
            )
            val y = if (above >= 0f) above else box.bottom + gap
            layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x.roundToInt(), y.roundToInt()) }
        },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Text(
            text = areaSizeText(current),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
        )
    }
}
