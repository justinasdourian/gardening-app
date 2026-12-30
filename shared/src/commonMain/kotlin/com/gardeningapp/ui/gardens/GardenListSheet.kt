package com.gardeningapp.ui.gardens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.Garden
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_garden_edit
import com.gardeningapp.shared.resources.a11y_garden_on_map
import com.gardeningapp.shared.resources.a11y_garden_open
import com.gardeningapp.shared.resources.gardens_add
import com.gardeningapp.shared.resources.gardens_title
import com.gardeningapp.ui.components.ReminderSheetFrame
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val PencilIcon = strokeIcon("EditGarden", "M4 20l1-4.5L16 4.5l3.5 3.5L8.5 19 4 20z")

/**
 * Every garden, to switch to or edit, and a button to add one. [isOnMap] tints the open one, which it isn't while the
 * list is open over Settings.
 */
@Composable
fun GardenListSheet(
    state: GardensUiState,
    isOnMap: Boolean,
    onPick: (gardenId: Long) -> Unit,
    onEdit: (gardenId: Long) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReminderSheetFrame(
        title = stringResource(Res.string.gardens_title),
        subtitle = null,
        onDismiss = onDismiss,
        message = {},
        modifier = modifier,
        footer = {
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().padding(top = Spacing.Medium)) {
                Text(stringResource(Res.string.gardens_add))
            }
        },
    ) {
        Column {
            state.gardens.forEach { summary ->
                val name = summary.garden.name
                val isCurrent = isOnMap && summary.garden.id == state.openId
                val open = stringResource(Res.string.a11y_garden_open, name)
                val onMap = stringResource(Res.string.a11y_garden_on_map)
                val line = gardenLine(summary)
                GardenRow(
                    summary = summary,
                    line = line,
                    onClick = { onPick(summary.garden.id) },
                    isCurrent = isCurrent,
                    description = listOfNotNull(open, line, onMap.takeIf { isCurrent }).joinToString(". "),
                ) {
                    IconButton(onClick = { onEdit(summary.garden.id) }) {
                        Icon(
                            PencilIcon,
                            contentDescription = stringResource(Res.string.a11y_garden_edit, name),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun GardenListSheetPreview() {
    val gardens = listOf("My garden", "Community plot").mapIndexed { index, name ->
        GardenSummary(Garden(index + 1L, name, "37206", "7b"), emptyList(), emptyList())
    }
    GardenTheme {
        GardenListSheet(GardensUiState(gardens, openId = 1), isOnMap = true, {}, {}, {}, {})
    }
}
