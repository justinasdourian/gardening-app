package com.gardeningapp.ui.todo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_todo_row_button
import com.gardeningapp.shared.resources.a11y_todo_see
import com.gardeningapp.shared.resources.details_edit
import com.gardeningapp.shared.resources.done
import com.gardeningapp.shared.resources.reminder_action_planted
import com.gardeningapp.shared.resources.reminder_delete
import com.gardeningapp.shared.resources.reminder_start_harvest
import com.gardeningapp.shared.resources.todo_see_planting
import com.gardeningapp.shared.resources.tray_cancel_plan
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.planting.displayName
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val CheckIcon = strokeIcon("Done", "M5 12.5l4.5 4.5L19 7.5")
private val EditIcon = strokeIcon("Edit", "M4 20l1-4.5L16 4.5l3.5 3.5L8.5 19 4 20zM14 6.5l3.5 3.5")
private val DeleteIcon = strokeIcon("Delete", "M6 6l12 12M18 6L6 18")

/** What she can do with one reminder: finish it, edit it, take it away or open its planting. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SingleActions(entry: TodoEntry, callbacks: TodoCallbacks, modifier: Modifier = Modifier) {
    val reminder = entry.reminder
    val name = entry.planting.displayName
    val isPlan = reminder.type == ReminderType.Plant
    val isStacked = LocalDensity.current.fontScale >= STACKED_FONT_SCALE
    val finish: @Composable (Modifier) -> Unit = { slot ->
        val onFinish = { callbacks.onFinish(reminder.id) }
        ActionButton(doLabel(reminder.type), name, CheckIcon, onFinish, slot, isPrimary = true)
    }
    val rest: @Composable (Modifier) -> Unit = { slot ->
        ActionButton(Res.string.details_edit, name, EditIcon, { callbacks.onEdit(reminder.id) }, slot)
        val removeRes = if (isPlan) Res.string.tray_cancel_plan else Res.string.reminder_delete
        val onRemove = {
            if (isPlan) callbacks.onCancelPlan(entry.planting.id) else callbacks.onDelete(reminder.id)
        }
        ActionButton(removeRes, name, DeleteIcon, onRemove, slot)
    }
    Column(modifier.fillMaxWidth().padding(bottom = Spacing.Medium)) {
        // At large text three equal buttons would cut "Start harvest" off, so the main one takes its own row.
        if (isStacked) {
            finish(Modifier.fillMaxWidth())
            Spacer(Modifier.height(Spacing.Small))
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        ) {
            val slot = if (isStacked) Modifier else Modifier.weight(1f)
            if (!isStacked) finish(slot)
            rest(slot)
        }
        val see = stringResource(Res.string.a11y_todo_see, name)
        TextButton(
            onClick = { callbacks.onSeePlanting(entry.planting.id) },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = see },
        ) {
            Text(stringResource(Res.string.todo_see_planting), Modifier.weight(1f))
            Text("›", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun ActionButton(
    labelRes: StringResource,
    name: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
) {
    val label = stringResource(labelRes)
    val description = stringResource(Res.string.a11y_todo_row_button, label, name)
    val described = modifier.semantics { contentDescription = description }
    val content: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(label, maxLines = 1, softWrap = false)
        }
    }
    val padding = ButtonDefaults.TextButtonContentPadding
    // Edit and Delete are white on the blush panel, which keeps them quieter than the main button.
    val colors = if (isPrimary) {
        ButtonDefaults.buttonColors()
    } else {
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        )
    }
    Button(onClick, described, shape = MaterialTheme.shapes.medium, colors = colors, contentPadding = padding) {
        content()
    }
}

private fun doLabel(type: ReminderType): StringResource = when (type) {
    ReminderType.Plant -> Res.string.reminder_action_planted
    ReminderType.Harvest -> Res.string.reminder_start_harvest
    else -> Res.string.done
}
