package com.gardeningapp.ui.todo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_todo_group_hide
import com.gardeningapp.shared.resources.a11y_todo_group_show
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.toShortDate
import com.gardeningapp.ui.components.toShortName
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * From this font scale up, the date goes above the text, the crop's drawing gives way, and the main action takes its
 * own row.
 */
internal const val STACKED_FONT_SCALE = 1.5f
private val DateColumnWidth = 56.dp
private val CropIconSize = 32.dp

/**
 * One line of To do, with its actions under it while [isOpen]. A later round of a repeat opens its planting instead,
 * since there is nothing to do about it yet.
 */
@Composable
fun TodoLineRow(
    line: TodoLine,
    isOpen: Boolean,
    unticked: Set<Long>,
    today: LocalDate,
    callbacks: TodoCallbacks,
    modifier: Modifier = Modifier,
    showDate: Boolean = true,
) {
    val opensPlanting = line.isLater && !line.isGroup
    val opened = remember { BringIntoViewRequester() }
    // A line opened near the foot of the list would leave its buttons behind the tabs.
    LaunchedEffect(isOpen) {
        if (isOpen) {
            // The actions take a frame to lay out.
            withFrameNanos {}
            opened.bringIntoView()
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth().bringIntoViewRequester(opened),
        shape = MaterialTheme.shapes.large,
        color = if (isOpen) GardenTheme.colors.quietPanel else Color.Transparent,
    ) {
        Column(Modifier.padding(horizontal = Spacing.Small)) {
            Head(line, isOpen.takeUnless { opensPlanting }, today, showDate) {
                if (opensPlanting) {
                    callbacks.onSeePlanting(line.entries.first().planting.id)
                } else {
                    callbacks.onToggle(line.key)
                }
            }
            if (isOpen && !opensPlanting) {
                if (line.isGroup) {
                    GroupActions(line, unticked, callbacks)
                } else {
                    SingleActions(line.entries.first(), callbacks)
                }
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            }
        }
    }
}

/** [isOpen] is null when the line doesn't open. */
@Composable
private fun Head(line: TodoLine, isOpen: Boolean?, today: LocalDate, showDate: Boolean, onClick: () -> Unit) {
    val isStacked = LocalDensity.current.fontScale >= STACKED_FONT_SCALE
    val clickLabel = if (line.isGroup) {
        stringResource(if (isOpen == true) Res.string.a11y_todo_group_hide else Res.string.a11y_todo_group_show)
    } else {
        null
    }
    val base = Modifier
        .fillMaxWidth()
        .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
        .semantics {
            when (isOpen) {
                true -> collapse {
                    onClick()
                    true
                }

                false -> expand {
                    onClick()
                    true
                }

                null -> Unit
            }
        }
        .padding(vertical = Spacing.Medium)
    if (isStacked) {
        Column(base, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
            if (showDate) DateColumn(line.date, isStacked = true)
            HeadText(line)
        }
    } else {
        Row(
            modifier = base,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showDate) DateColumn(line.date, isStacked = false)
            val planting = line.entries.first().planting
            CropIcon(planting.cropName, planting.variety, planting.isPlanned, CropIconSize)
            HeadText(line, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DateColumn(date: LocalDate, isStacked: Boolean) {
    val weekday = date.dayOfWeek.toShortName(LocalLocale.current)
    // The section heading gives the year, and leaving it off keeps the icons in one line.
    val day = date.toShortDate(withYear = false)
    val content: @Composable (Modifier, Modifier) -> Unit = { weekdayModifier, dayModifier ->
        Text(
            text = weekday,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = weekdayModifier,
        )
        Text(day, dayModifier, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
    if (isStacked) {
        // The two are set in different sizes, so they line up on their baselines.
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            content(Modifier.alignByBaseline(), Modifier.alignByBaseline())
        }
    } else {
        Column(Modifier.width(DateColumnWidth * LocalDensity.current.fontScale)) { content(Modifier, Modifier) }
    }
}

@Composable
private fun HeadText(line: TodoLine, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(lineTitle(line), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            text = lineSubtitle(line),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TodoLineRowPreview() {
    GardenTheme {
        Column {
            val lines = TodoPreviewData.state.sections.flatMap { it.lines }
            lines.forEach {
                TodoLineRow(it, it.isGroup, emptySet(), TodoPreviewData.today, TodoCallbacks.None)
            }
        }
    }
}
