package com.gardeningapp.ui.yard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_gardens_switch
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
import com.gardeningapp.ui.components.ChevronDown
import com.gardeningapp.ui.components.SettingsButton
import com.gardeningapp.ui.components.SystemBarIcons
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
    /** A short screen, such as a phone sideways: the title and counts share one line. */
    isCompact: Boolean = false,
    onSwitchGarden: () -> Unit = {},
) {
    val isEditing = state.mode is YardMode.Editing
    SystemBarIcons(areStatusIconsWhite = !isEditing)
    if (isEditing) {
        EditHeader(onDoneClick, modifier)
    } else {
        val title = GardenTitle(
            name = state.openGarden?.name ?: stringResource(Res.string.yard_title),
            onSwitch = onSwitchGarden.takeIf { state.hasGardens },
        )
        GardenHeader(title, yardSummary(state), isCompact, onSettingsClick, modifier)
    }
}

/** The garden's name, a button that switches gardens once [onSwitch] is set. */
private class GardenTitle(val name: String, val onSwitch: (() -> Unit)?)

@Composable
private fun GardenHeader(
    title: GardenTitle,
    summary: String,
    isCompact: Boolean,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val padding = if (isCompact) 0.dp else Spacing.Small
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(GardenTheme.colors.roma)
            .statusBarsPadding()
            .padding(start = Spacing.ExtraLarge, end = Spacing.Small, top = padding, bottom = padding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isCompact) {
            CompactTitle(title, summary, Modifier.weight(1f))
        } else {
            Title(title, summary, Modifier.weight(1f))
        }
        SettingsButton(onClick = onSettingsClick, tint = MaterialTheme.colorScheme.onError)
    }
}

@Composable
private fun Title(title: GardenTitle, summary: String, modifier: Modifier = Modifier) {
    // The summary sits beside the title when both fit on a line, and drops below it when they don't.
    FlowRow(
        modifier = modifier.padding(vertical = Spacing.Small),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Name(title, MaterialTheme.typography.headlineLarge, Modifier.alignByBaseline().padding(end = Spacing.Medium))
        Summary(summary, maxLines = 2, Modifier.alignByBaseline())
    }
}

@Composable
private fun CompactTitle(title: GardenTitle, summary: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        Name(title, MaterialTheme.typography.titleLarge, Modifier.alignByBaseline())
        Summary(summary, maxLines = 1, Modifier.alignByBaseline().weight(1f))
    }
}

/** The garden's name, with a chevron and tappable once she has two. A long one shrinks, then is cut off. */
@Composable
private fun Name(title: GardenTitle, style: TextStyle, modifier: Modifier = Modifier) {
    val spoken = stringResource(Res.string.a11y_gardens_switch, title.name)
    val onSwitch = title.onSwitch
    val tap = if (onSwitch == null) {
        Modifier
    } else {
        Modifier.clickable(role = Role.Button, onClick = onSwitch).heightIn(min = MinSwitchHeight)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
    }
    Row(modifier = modifier.then(tap), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            text = title.name,
            style = style.copy(color = MaterialTheme.colorScheme.onError),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = SmallestName, maxFontSize = style.fontSize),
            modifier = Modifier.weight(1f, fill = false),
        )
        if (onSwitch != null) Icon(ChevronDown, contentDescription = null, tint = MaterialTheme.colorScheme.onError)
    }
}

/**
 * The yard's counts. A line breaks only after a dot, never inside a count, and the text shrinks rather than take
 * more than [maxLines].
 */
@Composable
private fun Summary(summary: String, maxLines: Int, modifier: Modifier = Modifier) {
    val separator = stringResource(Res.string.yard_summary_separator)
    val style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onError)
    BasicText(
        text = unbroken(summary, separator),
        style = style,
        maxLines = maxLines,
        autoSize = TextAutoSize.StepBased(minFontSize = SmallestSummary, maxFontSize = style.fontSize),
        // Screen readers get the words with ordinary spaces.
        modifier = modifier.clearAndSetSemantics { text = AnnotatedString(summary) },
    )
}

/** [summary] with spaces that don't break, except the one after each dot of [separator]. */
internal fun unbroken(summary: String, separator: String): String = summary.split(separator)
    .joinToString(separator.trimEnd().replace(' ', NO_BREAK_SPACE) + " ") { it.replace(' ', NO_BREAK_SPACE) }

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

private const val NO_BREAK_SPACE = '\u00A0'
private val SmallestSummary = 10.sp
private val SmallestName = 20.sp
private val MinSwitchHeight = 48.dp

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
