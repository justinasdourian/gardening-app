package com.gardeningapp.ui.yard

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.gardeningapp.ui.components.HarvestBasket
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlin.math.max

/**
 * The basket, [since] and [last] on one line with a "·" between the two. When they don't all fit, [last] goes on its own
 * line without the "·".
 */
@Composable
fun HarvestLine(since: String, last: String?, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.bodyMedium
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Layout(
        contents = listOf(
            { HarvestBasket() },
            { Text(since, style = style, color = color) },
            { last?.let { Text("·", Modifier.semantics { hideFromAccessibility() }, color, style = style) } },
            { last?.let { Text(it, style = style, color = color) } },
        ),
        modifier = modifier,
    ) { (basketSlot, sinceSlot, dotSlot, lastSlot), constraints ->
        val gap = Spacing.ExtraSmall.roundToPx()
        val loose = Constraints(maxWidth = constraints.maxWidth)
        val basket = basketSlot.first().measure(loose)
        val dot = dotSlot.firstOrNull()?.measure(loose)
        val lastText = lastSlot.firstOrNull()?.measure(loose)
        val sinceWidth = sinceSlot.first().maxIntrinsicWidth(Constraints.Infinity)
        val extra = if (dot == null || lastText == null) 0 else dot.width + lastText.width + 2 * gap
        val isOneLine = basket.width + gap + sinceWidth + extra <= constraints.maxWidth
        val sinceRoom = (constraints.maxWidth - basket.width - gap).coerceAtLeast(0)
        val sinceText = sinceSlot.first().measure(Constraints(maxWidth = sinceRoom))
        val firstHeight = max(basket.height, sinceText.height)
        val secondHeight = if (isOneLine) 0 else lastText?.height ?: 0
        val firstWidth = basket.width + gap + sinceText.width + if (isOneLine) extra else 0
        val width = max(firstWidth, if (isOneLine) 0 else lastText?.width ?: 0)
        layout(width.coerceIn(constraints.minWidth, constraints.maxWidth), firstHeight + secondHeight) {
            basket.placeRelative(0, (firstHeight - basket.height) / 2)
            var x = basket.width + gap
            sinceText.placeRelative(x, (firstHeight - sinceText.height) / 2)
            x += sinceText.width + gap
            if (isOneLine && dot != null && lastText != null) {
                dot.placeRelative(x, (firstHeight - dot.height) / 2)
                lastText.placeRelative(x + dot.width + gap, (firstHeight - lastText.height) / 2)
            } else {
                lastText?.placeRelative(0, firstHeight)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 320)
@Composable
private fun HarvestLinePreview() {
    GardenTheme {
        HarvestLine(since = "Harvesting since Nov 22, 2025", last = "Last harvest 12 days ago")
    }
}
