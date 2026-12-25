package com.gardeningapp.ui.yard

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.view.WindowCompat
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.done
import com.gardeningapp.shared.resources.edit_hint
import com.gardeningapp.shared.resources.edit_title
import com.gardeningapp.shared.resources.yard_bed_count
import com.gardeningapp.shared.resources.yard_loading
import com.gardeningapp.shared.resources.yard_no_beds
import com.gardeningapp.shared.resources.yard_planned_count
import com.gardeningapp.shared.resources.yard_planted_count
import com.gardeningapp.shared.resources.yard_summary_separator
import com.gardeningapp.shared.resources.yard_title
import com.gardeningapp.ui.components.SettingsButton
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The bar across the top of the Garden screen: red with the yard's summary, or the tinted edit bar with Done.
 * It runs under the status bar, and turns the status bar's icons white while it is red.
 */
@Composable
fun YardHeader(
    state: YardUiState,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSettingsClick: () -> Unit = {},
) {
    val isEditing = state.mode is YardMode.Editing
    WhiteStatusBarIcons(areWhite = !isEditing)
    if (isEditing) {
        EditHeader(onDoneClick, modifier)
    } else {
        GardenHeader(yardSummary(state), onSettingsClick, modifier)
    }
}

@Composable
private fun GardenHeader(summary: String, onSettingsClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(GardenTheme.colors.roma)
            .statusBarsPadding()
            .padding(start = Spacing.ExtraLarge, end = Spacing.Small, top = Spacing.Small, bottom = Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Title(summary, Modifier.weight(1f))
        SettingsButton(onClick = onSettingsClick, tint = MaterialTheme.colorScheme.onError)
    }
}

@Composable
private fun Title(summary: String, modifier: Modifier = Modifier) {
    // The summary sits beside the title when both fit on a line, and drops below it when they don't.
    FlowRow(
        modifier = modifier.padding(vertical = Spacing.Small),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(Res.string.yard_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onError,
            modifier = Modifier.alignByBaseline().padding(end = Spacing.Medium),
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onError,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

@Composable
private fun EditHeader(onDoneClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(GardenTheme.colors.editHeader)
            .statusBarsPadding()
            .padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(Res.string.edit_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(Res.string.edit_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onDoneClick) { Text(stringResource(Res.string.done)) }
    }
}

/** The app's status bar icons are dark. This turns them white for as long as it is shown with [areWhite]. */
@Composable
private fun WhiteStatusBarIcons(areWhite: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, areWhite) {
        // Previews and other hosts that aren't an activity have no status bar to change.
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = !areWhite
        onDispose { controller?.isAppearanceLightStatusBars = true }
    }
}

/** "3 beds · 12 squares planted · 2 planned", or "No beds yet". */
@Composable
private fun yardSummary(state: YardUiState): String {
    if (state.beds.isEmpty()) {
        return stringResource(if (state.isLoaded) Res.string.yard_no_beds else Res.string.yard_loading)
    }
    val parts = buildList {
        add(pluralStringResource(Res.plurals.yard_bed_count, state.beds.size, state.beds.size))
        val planted = state.plantedCount
        add(pluralStringResource(Res.plurals.yard_planted_count, planted, planted.toWholeNumber()))
        if (state.plannedCount > 0) {
            val planned = state.plannedCount
            add(pluralStringResource(Res.plurals.yard_planned_count, planned, planned.toWholeNumber()))
        }
    }
    return parts.joinToString(stringResource(Res.string.yard_summary_separator))
}

@Preview
@Composable
private fun YardHeaderPreview() {
    GardenTheme {
        Column {
            YardHeader(YardPreviewData.state, onDoneClick = {})
            YardHeader(YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 2)), onDoneClick = {})
        }
    }
}
