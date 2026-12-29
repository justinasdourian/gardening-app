package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.cancel
import com.gardeningapp.shared.resources.zone_name
import com.gardeningapp.shared.resources.zone_pick
import com.gardeningapp.shared.resources.zone_pick_note
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val RowHeight = 48.dp

/** Zones listed above the chosen one when the list opens. */
private const val ROWS_ABOVE = 2
private const val FIRST_ZONE_SHOWN = "7a"

/** All the zones with how cold each gets. A tap picks one. */
@Composable
internal fun ZonePickerDialog(
    selected: String?,
    onPick: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val start = ZONE_NAMES.indexOf(selected ?: FIRST_ZONE_SHOWN)
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (start - ROWS_ABOVE).coerceAtLeast(0))
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(stringResource(Res.string.zone_pick)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                Text(stringResource(Res.string.zone_pick_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyColumn(state = list, modifier = Modifier.weight(1f, fill = false)) {
                    items(ZONE_NAMES, key = { it }) { zone -> ZoneRow(zone, zone == selected) { onPick(zone) } }
                }
            }
        },
        confirmButton = { TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun ZoneRow(zone: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = Spacing.ExtraSmall),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Column {
            Text(
                text = stringResource(Res.string.zone_name, zone),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(zoneRange(zone), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
