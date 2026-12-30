package com.gardeningapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_days_after_planting
import com.gardeningapp.shared.resources.reminder_days_after_sowing
import com.gardeningapp.shared.resources.undo
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Goes up each time what is on the phone is replaced from her account. */
val LocalPhoneVersion = compositionLocalOf { 0 }

/**
 * Shows [message] in a snackbar, then reports it through [onDismiss]. Pass the message to one host at a time: the one
 * on top, since a sheet hides whatever is behind it.
 */
@Composable
fun MessageHost(
    message: Message?,
    today: LocalDate,
    onDismiss: (Message) -> Unit,
    onUndo: (Message) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hostState = remember { SnackbarHostState() }
    val text = message?.let { messageText(it, today) }
    val undoLabel = stringResource(Res.string.undo)
    val currentDismiss by rememberUpdatedState(onDismiss)
    val currentUndo by rememberUpdatedState(onUndo)
    var showing by remember { mutableStateOf<Message?>(null) }
    // An Undo from before the phone caught up with her account would take back something that is no longer there.
    val version = LocalPhoneVersion.current
    val since = remember(message) { version }
    val isStale = message != null && message.isUndoable && since != version
    LaunchedEffect(message, isStale) {
        if (message == null || text == null) return@LaunchedEffect
        if (isStale) {
            currentDismiss(message)
            return@LaunchedEffect
        }
        showing = message
        val result = hostState.showSnackbar(
            message = text,
            actionLabel = undoLabel.takeIf { message.isUndoable },
            // With an action, a snackbar otherwise stays until tapped.
            duration = if (message.isUndoable) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) currentUndo(message)
        showing = null
        currentDismiss(message)
    }
    // Leaving the screen cancels the wait above, and the message would show again on the way back.
    DisposableEffect(Unit) {
        onDispose { showing?.let(currentDismiss) }
    }
    SnackbarHost(hostState = hostState, modifier = modifier) { Snackbar(it, shape = MaterialTheme.shapes.medium) }
}

@Composable
private fun messageText(message: Message, today: LocalDate): String {
    val args = message.args.map { formatArg(it, today) }
    return if (message.pluralsRes != null) {
        pluralStringResource(message.pluralsRes, message.quantity, *args.toTypedArray())
    } else {
        stringResource(requireNotNull(message.textRes) { "A message has text or plurals" }, *args.toTypedArray())
    }
}

@Composable
private fun formatArg(arg: Any, today: LocalDate): Any = when (arg) {
    is LocalDate -> arg.toDayDate(withYear = arg.year != today.year)

    is MessageArg.Text -> stringResource(arg.textRes)

    is MessageArg.DaysAfterPlanting -> pluralStringResource(
        if (arg.isSown) Res.plurals.reminder_days_after_sowing else Res.plurals.reminder_days_after_planting,
        arg.days,
        arg.days,
    )

    // Strings and numbers go through as they are: a number fills a %d.
    else -> arg
}
