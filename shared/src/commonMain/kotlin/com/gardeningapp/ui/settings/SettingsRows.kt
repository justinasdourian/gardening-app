package com.gardeningapp.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.theme.Spacing

private val MinRowHeight = 68.dp
private val ChevronIcon = strokeIcon("Chevron", "M9 5l7 7-7 7")

/** A title with a line under it. */
@Composable
internal fun TextRow(title: String, line: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = MinRowHeight).padding(vertical = Spacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Lines(title, line)
        }
        HorizontalDivider()
    }
}

/** A title and line with a switch, flipped by tapping anywhere on the row. */
@Composable
internal fun ToggleRow(
    title: String,
    line: String,
    isOn: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = isOn, role = Role.Switch, onValueChange = onToggle)
                .heightIn(min = MinRowHeight)
                .padding(vertical = Spacing.Small),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Lines(title, line)
            Switch(checked = isOn, onCheckedChange = null)
        }
        HorizontalDivider()
    }
}

/** A row that opens something. */
@Composable
internal fun LinkRow(title: String, line: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = MinRowHeight)
                .padding(vertical = Spacing.Small),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Lines(title, line)
            Icon(ChevronIcon, contentDescription = null)
        }
        HorizontalDivider()
    }
}

/** A row whose text does one thing and whose switch, set apart by a rule, turns it on or off. */
@Composable
internal fun SwitchedRow(
    title: String,
    line: String,
    isOn: Boolean,
    switchLabel: String,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
                    .heightIn(min = MinRowHeight)
                    .padding(vertical = Spacing.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Lines(title, line)
            }
            VerticalDivider(Modifier.fillMaxHeight().padding(vertical = Spacing.Medium))
            Switch(
                checked = isOn,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = switchLabel },
            )
        }
        HorizontalDivider()
    }
}

@Composable
private fun RowScope.Lines(title: String, line: String) {
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
