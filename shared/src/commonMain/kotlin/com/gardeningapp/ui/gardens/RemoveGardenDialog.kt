package com.gardeningapp.ui.gardens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.garden_remove_body_all
import com.gardeningapp.shared.resources.garden_remove_body_all_nobeds
import com.gardeningapp.shared.resources.garden_remove_body_empty
import com.gardeningapp.shared.resources.garden_remove_body_growing
import com.gardeningapp.shared.resources.garden_remove_body_growing_planned
import com.gardeningapp.shared.resources.garden_remove_body_past
import com.gardeningapp.shared.resources.garden_remove_body_past_nobeds
import com.gardeningapp.shared.resources.garden_remove_body_plans
import com.gardeningapp.shared.resources.garden_remove_body_plans_past
import com.gardeningapp.shared.resources.garden_remove_history_too
import com.gardeningapp.shared.resources.garden_remove_keep
import com.gardeningapp.shared.resources.garden_remove_plans
import com.gardeningapp.shared.resources.garden_remove_plantings
import com.gardeningapp.shared.resources.remove_confirm
import com.gardeningapp.shared.resources.remove_title
import com.gardeningapp.shared.resources.yard_bed_count
import com.gardeningapp.ui.components.UndoWarningText
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val MinTickHeight = 48.dp

/** Says what removing the garden takes with it, and offers to delete its history too. */
@Composable
fun RemoveGardenDialog(
    removal: GardenRemoval,
    onDeletesHistoryChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onKeep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onKeep,
        modifier = modifier,
        title = { Text(stringResource(Res.string.remove_title, removal.name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Spacing.Medium)) {
                UndoWarningText(removalBody(removal))
                if (removal.offersDeleteHistory) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MinTickHeight)
                            .toggleable(
                                removal.deletesHistory,
                                role = Role.Checkbox,
                                onValueChange = onDeletesHistoryChange,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = removal.deletesHistory, onCheckedChange = null)
                        Text(stringResource(Res.string.garden_remove_history_too))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.remove_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(Res.string.garden_remove_keep)) } },
    )
}

@Composable
private fun removalBody(removal: GardenRemoval): String {
    val bedCount = removal.bedCount
    val beds = pluralStringResource(Res.plurals.yard_bed_count, bedCount, bedCount)
    if (removal.deletesHistory) {
        return if (bedCount == 0) {
            stringResource(Res.string.garden_remove_body_all_nobeds)
        } else {
            pluralStringResource(Res.plurals.garden_remove_body_all, bedCount, bedCount)
        }
    }
    val growingCount = removal.growingCount
    val growing = pluralStringResource(Res.plurals.garden_remove_plantings, growingCount, growingCount)
    val plannedCount = removal.plannedCount
    val planned = pluralStringResource(Res.plurals.garden_remove_plans, plannedCount, plannedCount)
    return when {
        growingCount > 0 && plannedCount > 0 ->
            stringResource(Res.string.garden_remove_body_growing_planned, beds, growing, planned)

        growingCount > 0 -> stringResource(Res.string.garden_remove_body_growing, beds, growing)

        plannedCount > 0 && removal.hasHistory ->
            stringResource(Res.string.garden_remove_body_plans_past, beds, planned)

        plannedCount > 0 -> stringResource(Res.string.garden_remove_body_plans, beds, planned)

        !removal.hasHistory -> stringResource(Res.string.garden_remove_body_empty)

        bedCount > 0 -> stringResource(Res.string.garden_remove_body_past, beds)

        else -> stringResource(Res.string.garden_remove_body_past_nobeds)
    }
}

@Preview
@Composable
private fun RemoveGardenDialogPreview() {
    GardenTheme {
        RemoveGardenDialog(
            removal = GardenRemoval(2, "Community plot", 2, 4, 1, hasHistory = true),
            onDeletesHistoryChange = {},
            onConfirm = {},
            onKeep = {},
        )
    }
}
