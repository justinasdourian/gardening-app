package com.gardeningapp.ui.todo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.planting.displayName
import com.gardeningapp.ui.theme.Spacing

private val TickRowHeight = 56.dp

/** The plantings of a group line, each to untick or open, and the button that marks the ticked ones done. */
@Composable
fun GroupActions(line: TodoLine, unticked: Set<Long>, callbacks: TodoCallbacks, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(bottom = Spacing.Medium)) {
        line.entries.forEach { entry ->
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            TickRow(entry, isTicked = entry.reminder.id !in unticked, canTick = !line.isLater, callbacks = callbacks)
        }
        if (!line.isLater) {
            val count = line.entries.count { it.reminder.id !in unticked }
            Button(
                onClick = { callbacks.onFinishGroup(line) },
                enabled = count > 0,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.Medium),
            ) {
                Text(allLabel(line.type, count))
            }
        }
    }
}

@Composable
private fun TickRow(entry: TodoEntry, isTicked: Boolean, canTick: Boolean, callbacks: TodoCallbacks) {
    val name = entry.planting.displayName
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val checkbox = stringResource(R.string.a11y_todo_group_planting, name, entry.bedName)
        val base = Modifier.weight(1f).heightIn(min = TickRowHeight)
        val row = if (canTick) {
            base.toggleable(value = isTicked, role = Role.Checkbox) { callbacks.onTick(entry.reminder.id) }
                .semantics(mergeDescendants = true) { contentDescription = checkbox }
        } else {
            base
        }
        Row(
            modifier = row.padding(vertical = Spacing.ExtraSmall),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (canTick) Checkbox(checked = isTicked, onCheckedChange = null)
            Column {
                Text(name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = entry.bedName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val see = stringResource(R.string.a11y_todo_see, name)
        IconButton(
            onClick = { callbacks.onSeePlanting(entry.planting.id) },
            modifier = Modifier.semantics { contentDescription = see },
        ) {
            Text("›", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun allLabel(type: ReminderType, count: Int): String {
    val plurals = when (type) {
        ReminderType.Plant -> R.plurals.todo_mark_n_planted
        ReminderType.Harvest -> R.plurals.todo_start_n_harvests
        else -> R.plurals.todo_mark_n_done
    }
    return pluralStringResource(plurals, count, count)
}
