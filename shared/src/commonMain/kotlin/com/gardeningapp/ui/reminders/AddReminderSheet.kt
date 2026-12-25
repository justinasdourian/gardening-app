package com.gardeningapp.ui.reminders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_add_title
import com.gardeningapp.shared.resources.reminder_new
import com.gardeningapp.shared.resources.reminder_yours
import com.gardeningapp.ui.components.ChevronRight
import com.gardeningapp.ui.components.ChevronSize
import com.gardeningapp.ui.components.ReminderSheetFrame
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val RowHeight = 56.dp

/** What can be added to [planting]: Thin or Fertilize if it isn't on, one from her list, or a new one. */
@Composable
fun AddReminderSheet(
    planting: Planting,
    subtitle: String,
    book: ReminderBook,
    callbacks: ReminderCallbacks,
    message: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReminderSheetFrame(
        title = stringResource(Res.string.reminder_add_title),
        subtitle = subtitle,
        onDismiss = callbacks.onDismiss,
        message = message,
        modifier = modifier,
    ) {
        Choices(planting, book, callbacks)
        Button(onClick = { callbacks.onAddCustom(null) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.reminder_new))
        }
    }
}

/** The types she can add and the ones from her own list, one row each. */
@Composable
private fun Choices(planting: Planting, book: ReminderBook, callbacks: ReminderCallbacks) {
    val current = book.of(planting.id).filterNot { it.isFinished }
    val on = current.filter { ReminderSchedule.isOn(it, book.usual) }
    Column {
        listOf(ReminderType.Thin, ReminderType.Fertilize)
            .filter { type -> on.none { it.type == type } }
            .forEach { type ->
                Choice(stringResource(type.labelRes)) { callbacks.onAddType(type) }
            }
        val mine = book.saved.filter { saved -> current.none { it.title == saved.title } }
        if (mine.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.reminder_yours),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.Large).semantics { heading() },
            )
            mine.forEach { saved -> Choice(saved.title) { callbacks.onAddCustom(saved.id) } }
        }
    }
}

@Composable
private fun Choice(text: String, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(
                role = Role.Button,
                onClick = onClick,
            ).heightIn(min = RowHeight),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(ChevronRight, contentDescription = null, modifier = Modifier.size(ChevronSize))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
    }
}
