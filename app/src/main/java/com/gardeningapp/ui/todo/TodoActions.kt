package com.gardeningapp.ui.todo

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.gardeningapp.R
import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.planting.displayName
import com.gardeningapp.ui.theme.Spacing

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
    Column(modifier.fillMaxWidth().padding(bottom = Spacing.Medium)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        ) {
            ActionButton(doLabel(reminder.type), name, CheckIcon, isPrimary = true) { callbacks.onFinish(reminder.id) }
            ActionButton(R.string.details_edit, name, EditIcon) { callbacks.onEdit(reminder.id) }
            ActionButton(if (isPlan) R.string.tray_cancel_plan else R.string.reminder_delete, name, DeleteIcon) {
                if (isPlan) callbacks.onCancelPlan(entry.planting.id) else callbacks.onDelete(reminder.id)
            }
        }
        val see = stringResource(R.string.a11y_todo_see, name)
        TextButton(
            onClick = { callbacks.onSeePlanting(entry.planting.id) },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = see },
        ) {
            Text(stringResource(R.string.todo_see_planting), Modifier.weight(1f))
            Text("›", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowScope.ActionButton(
    @StringRes labelRes: Int,
    name: String,
    icon: ImageVector,
    isPrimary: Boolean = false,
    onClick: () -> Unit,
) {
    val label = stringResource(labelRes)
    val description = stringResource(R.string.a11y_todo_row_button, label, name)
    val modifier = Modifier.weight(1f).semantics { contentDescription = description }
    val content: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(label, maxLines = 1, softWrap = false)
        }
    }
    val padding = ButtonDefaults.TextButtonContentPadding
    if (isPrimary) {
        Button(onClick, modifier, shape = MaterialTheme.shapes.medium, contentPadding = padding) { content() }
    } else {
        OutlinedButton(onClick, modifier, shape = MaterialTheme.shapes.medium, contentPadding = padding) { content() }
    }
}

@StringRes
private fun doLabel(type: ReminderType): Int = when (type) {
    ReminderType.Plant -> R.string.reminder_action_planted
    ReminderType.Harvest -> R.string.reminder_start_harvest
    else -> R.string.done
}
