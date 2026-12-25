package com.gardeningapp.ui.reminders

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gardeningapp.data.Bed
import com.gardeningapp.data.Planting
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.todo_group_title_custom
import com.gardeningapp.shared.resources.todo_row_place
import com.gardeningapp.ui.planting.displayName
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Shows the sheet or dialog for [sheet], or nothing. [message] is shown on whatever sheet is open. */
@Composable
fun ReminderOverlay(
    sheet: ReminderSheet,
    book: ReminderBook,
    plantingById: (Long) -> Planting?,
    bedById: (Long) -> Bed?,
    today: LocalDate,
    callbacks: ReminderCallbacks,
    message: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val plantingId = when (sheet) {
        ReminderSheet.None -> return
        is ReminderSheet.Edit -> sheet.form.plantingId
        is ReminderSheet.Add -> sheet.plantingId
        is ReminderSheet.PickDay -> sheet.plantingId
        is ReminderSheet.ConfirmDelete -> sheet.plantingId
    }
    val planting = plantingById(plantingId) ?: return
    val bedName = bedById(planting.bedId)?.name.orEmpty()
    var subtitle = stringResource(Res.string.todo_row_place, planting.displayName, bedName)
    // A group line's day is asked once, for all of them.
    val group = (sheet as? ReminderSheet.PickDay)?.groupIds.orEmpty()
    var earliest = planting.plantedDate
    if (group.isNotEmpty()) {
        val first = book.byId(group.first()) ?: return
        subtitle = pluralStringResource(
            Res.plurals.todo_group_title_custom,
            group.size,
            reminderTitle(first),
            group.size,
        )
        earliest = group.mapNotNull { id -> book.byId(id)?.let { plantingById(it.plantingId)?.plantedDate } }.max()
    }
    when (sheet) {
        ReminderSheet.None -> Unit

        is ReminderSheet.Edit -> EditReminderSheet(sheet.form, subtitle, callbacks, message, modifier)

        is ReminderSheet.Add -> AddReminderSheet(planting, subtitle, book, callbacks, message, modifier)

        is ReminderSheet.PickDay -> WhenDoneSheet(
            picker = sheet,
            planting = planting,
            reminder = sheet.reminderId?.let(book::byId),
            subtitle = subtitle,
            today = today,
            earliest = earliest,
            callbacks = callbacks,
            message = message,
            modifier = modifier,
        )

        is ReminderSheet.ConfirmDelete -> book.byId(sheet.reminderId)?.let { reminder ->
            DeleteReminderDialog(
                reminder = reminder,
                name = planting.displayName,
                bedName = bedName,
                onConfirm = callbacks.onDeleteConfirm,
                onKeep = callbacks.onDismiss,
                modifier = modifier,
            )
        }
    }
}
