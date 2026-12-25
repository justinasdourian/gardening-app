package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.BedArea
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.form_subtitle
import com.gardeningapp.ui.planting.areaSizeText
import com.gardeningapp.ui.theme.Spacing
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

private val ReadoutGap = 8.dp

/**
 * The size of the rectangle being placed, resized or lifted, such as "28 × 44 in", centered above [box], or below it
 * when there is no room above. [area] is as drawn on the map, so width comes first as seen. [bedName] goes first when a lift would drop into another bed. [box] is read while placing, so it follows the finger and the map.
 */
@Composable
internal fun SizeReadout(area: BedArea, box: () -> Rect, modifier: Modifier = Modifier, bedName: String? = null) {
    Surface(
        modifier = modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            val rect = box()
            val gap = ReadoutGap.roundToPx()
            val above = rect.top - placeable.height - gap
            val x = (rect.center.x - placeable.width / 2f).coerceIn(
                0f,
                (constraints.maxWidth - placeable.width).coerceAtLeast(0).toFloat(),
            )
            val y = if (above >= 0f) above else rect.bottom + gap
            layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x.roundToInt(), y.roundToInt()) }
        },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        val size = areaSizeText(area)
        Text(
            text = if (bedName == null) size else stringResource(Res.string.form_subtitle, bedName, size),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
        )
    }
}
