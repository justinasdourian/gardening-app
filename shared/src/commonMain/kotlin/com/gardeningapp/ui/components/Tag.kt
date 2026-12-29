package com.gardeningapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val PlanOutlineWidth = 2.dp
private val PlanDash = 5.dp
private val PlanGap = 3.dp

/** What kind of fact a [Tag] states, which picks its color. */
enum class TagKind { Date, Growing, Count, Plan }

/** One short fact about a planting on a pill, with [leading] before the words. */
@Composable
fun Tag(text: String, kind: TagKind, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val content = when (kind) {
        TagKind.Date -> colors.onPrimaryContainer
        TagKind.Growing -> GardenTheme.colors.onGrowingTag
        TagKind.Count -> colors.onSurface
        TagKind.Plan -> colors.primary
    }
    val background = when (kind) {
        TagKind.Date -> Modifier.background(colors.primaryContainer, CircleShape)

        TagKind.Growing -> Modifier.background(GardenTheme.colors.growingTag, CircleShape)

        TagKind.Count -> Modifier.background(colors.surfaceContainer, CircleShape)

        TagKind.Plan -> Modifier.drawBehind {
            val width = PlanOutlineWidth.toPx()
            val dashes = floatArrayOf(PlanDash.toPx(), PlanGap.toPx())
            drawRoundRect(
                color = content,
                topLeft = Offset(width / 2, width / 2),
                size = Size(size.width - width, size.height - width),
                cornerRadius = CornerRadius(size.height / 2),
                style = Stroke(width, pathEffect = PathEffect.dashPathEffect(dashes)),
            )
        }
    }
    Row(
        modifier = modifier.then(background).padding(horizontal = Spacing.Medium, vertical = Spacing.ExtraSmall),
        horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Preview(showBackground = true)
@Composable
private fun TagPreview() {
    GardenTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            Tag("12 days ago", TagKind.Date)
            Tag("2 plants", TagKind.Count)
            Tag("Growing", TagKind.Growing)
            Tag("Planned", TagKind.Plan)
        }
    }
}
