package com.gardeningapp.ui.gardens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.tray_planted
import com.gardeningapp.shared.resources.yard_bed_count
import com.gardeningapp.shared.resources.yard_no_beds
import com.gardeningapp.shared.resources.yard_planned_count
import com.gardeningapp.shared.resources.yard_summary_separator
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val MinRowHeight = 68.dp

/** At this text size the plan would squeeze the name, so it is left out. */
private const val NO_PLAN_FONT_SCALE = 1.5f

/**
 * A garden in a list: its plan, name and [line], tapped to pick it. [isCurrent] tints it, and [trailing] holds a
 * second button such as Edit. Off while [isEnabled] is false.
 */
@Composable
fun GardenRow(
    summary: GardenSummary,
    line: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    isEnabled: Boolean = true,
    description: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = MinRowHeight)
                    .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick)
                    .semantics(mergeDescendants = true) { description?.let { contentDescription = it } }
                    .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (LocalDensity.current.fontScale < NO_PLAN_FONT_SCALE) GardenPlan(summary)
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                Column(Modifier.weight(1f)) {
                    Text(
                        text = summary.garden.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isEnabled) MaterialTheme.colorScheme.onSurface else muted,
                    )
                    Text(text = line, style = MaterialTheme.typography.bodyMedium, color = muted)
                }
            }
            trailing()
        }
    }
}

/** "3 beds · 12 planted · 2 planned", or "No beds yet". */
@Composable
fun gardenLine(summary: GardenSummary): String {
    if (summary.beds.isEmpty()) return stringResource(Res.string.yard_no_beds)
    val parts = buildList {
        add(pluralStringResource(Res.plurals.yard_bed_count, summary.beds.size, summary.beds.size))
        val planted = summary.plantedCount
        add(pluralStringResource(Res.plurals.tray_planted, planted, planted.toWholeNumber()))
        val planned = summary.plannedCount
        if (planned > 0) add(pluralStringResource(Res.plurals.yard_planned_count, planned, planned.toWholeNumber()))
    }
    return parts.joinToString(stringResource(Res.string.yard_summary_separator))
}
