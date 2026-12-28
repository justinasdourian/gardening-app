package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.add_bed_confirm
import com.gardeningapp.shared.resources.add_bed_length
import com.gardeningapp.shared.resources.add_bed_longer
import com.gardeningapp.shared.resources.add_bed_narrower
import com.gardeningapp.shared.resources.add_bed_note
import com.gardeningapp.shared.resources.add_bed_overlap
import com.gardeningapp.shared.resources.add_bed_shorter
import com.gardeningapp.shared.resources.add_bed_title
import com.gardeningapp.shared.resources.add_bed_wider
import com.gardeningapp.shared.resources.add_bed_width
import com.gardeningapp.ui.components.StepperField
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val WarningIconSize = 20.dp

/**
 * The panel under the outline of a new bed: its size steppers and the Add button. It sits over the map instead of
 * opening a sheet, so the map above keeps taking drags. [canAdd] is false while the outline overlaps a bed.
 */
@Composable
fun AddBedPanel(
    adding: YardMode.Adding,
    canAdd: Boolean,
    onSizeChange: (width: Int, length: Int) -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = Spacing.ExtraSmall,
    ) {
        // The button stays whole at the bottom, and what's above it scrolls when the card is too short for it.
        Column(
            modifier = Modifier.padding(Spacing.Large),
            verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                val room = constraints.maxHeight
                Box(Modifier.verticalScroll(rememberScrollState())) { Fields(adding, room, onSizeChange) }
            }
            // Says why Add is off, so it stays with the button.
            if (!canAdd) OverlapWarning()
            Button(
                onClick = onConfirm,
                enabled = canAdd && adding.name.isNotBlank() && !adding.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(Res.string.add_bed_confirm, adding.name))
            }
        }
    }
}

/**
 * The title, the size steppers and the note. In less than [room] pixels for all three, the title goes first and then
 * the note, so the sizes she came to set show whole.
 */
@Composable
private fun Fields(adding: YardMode.Adding, room: Int, onSizeChange: (width: Int, length: Int) -> Unit) {
    SubcomposeLayout { constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        fun measured(slot: Int, content: @Composable () -> Unit) = subcompose(slot, content).single().measure(loose)

        val title = measured(0) {
            Text(text = stringResource(Res.string.add_bed_title), style = MaterialTheme.typography.headlineSmall)
        }
        val sizes = measured(1) { SizeSteppers(adding, onSizeChange) }
        val note = measured(2) {
            Text(
                text = stringResource(Res.string.add_bed_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val gap = Spacing.Medium.roundToPx()
        val shown = listOf(listOf(title, sizes, note), listOf(sizes, note))
            .firstOrNull { parts -> parts.sumOf { it.height } + gap * (parts.size - 1) <= room }
            ?: listOf(sizes)
        layout(constraints.maxWidth, shown.sumOf { it.height } + gap * (shown.size - 1)) {
            var y = 0
            shown.forEach {
                it.placeRelative(0, y)
                y += it.height + gap
            }
        }
    }
}

@Composable
private fun SizeSteppers(adding: YardMode.Adding, onSizeChange: (width: Int, length: Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        StepperField(
            label = stringResource(Res.string.add_bed_width),
            value = adding.columnCount,
            range = GardenRepository.BED_SIZE_RANGE,
            lessDescription = stringResource(Res.string.add_bed_narrower),
            moreDescription = stringResource(Res.string.add_bed_wider),
            onValueChange = { onSizeChange(it, adding.rowCount) },
            modifier = Modifier.weight(1f),
        )
        StepperField(
            label = stringResource(Res.string.add_bed_length),
            value = adding.rowCount,
            range = GardenRepository.BED_SIZE_RANGE,
            lessDescription = stringResource(Res.string.add_bed_shorter),
            moreDescription = stringResource(Res.string.add_bed_longer),
            onValueChange = { onSizeChange(adding.columnCount, it) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun OverlapWarning() {
    Surface(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = GardenTheme.colors.noticeContainer,
        contentColor = GardenTheme.colors.noticeContent,
    ) {
        Row(
            modifier = Modifier.padding(Spacing.Medium),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                YardIcons.Notice,
                contentDescription = null,
                tint = GardenTheme.colors.noticeIcon,
                modifier = Modifier.size(WarningIconSize),
            )
            Text(text = stringResource(Res.string.add_bed_overlap), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val PreviewAdding = YardMode.Adding(BedPlacement(0, 0), rowCount = 8, columnCount = 4, name = "Bed 3")

@Preview
@Composable
private fun AddBedPanelPreview() {
    GardenTheme { AddBedPanel(PreviewAdding, canAdd = true, onSizeChange = { _, _ -> }, onConfirm = {}) }
}

@Preview
@Composable
private fun OverlappingAddBedPanelPreview() {
    GardenTheme { AddBedPanel(PreviewAdding, canAdd = false, onSizeChange = { _, _ -> }, onConfirm = {}) }
}
