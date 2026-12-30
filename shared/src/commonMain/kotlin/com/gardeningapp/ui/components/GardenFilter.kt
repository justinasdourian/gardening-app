package com.gardeningapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_garden_filter
import com.gardeningapp.shared.resources.garden_filter_all
import com.gardeningapp.shared.resources.garden_filter_removed
import com.gardeningapp.shared.resources.garden_filter_title
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** A garden To do or History can be narrowed to. */
data class GardenOption(val id: Long, val name: String, val isRemoved: Boolean = false)

private val MinRowHeight = 56.dp
private val MinButtonHeight = 48.dp

/** "All gardens", or the one she picked, opening a short list to pick from. */
@Composable
fun GardenFilter(
    options: List<GardenOption>,
    selectedId: Long?,
    onPick: (gardenId: Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val selected = options.firstOrNull { it.id == selectedId }
    val all = stringResource(Res.string.garden_filter_all)
    val name = selected?.name ?: all
    val spoken = stringResource(Res.string.a11y_garden_filter, name)
    val tint = if (selected == null) Color.Transparent else MaterialTheme.colorScheme.secondaryContainer
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(tint)
            .clickable(role = Role.Button) { isOpen = true }
            .heightIn(min = MinButtonHeight)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .padding(horizontal = Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Icon(ChevronDown, contentDescription = null)
    }
    if (isOpen) {
        ReminderSheetFrame(
            title = stringResource(Res.string.garden_filter_title),
            subtitle = null,
            onDismiss = { isOpen = false },
            message = {},
        ) {
            Column {
                val pick = { id: Long? ->
                    isOpen = false
                    onPick(id)
                }
                FilterRow(all, isRemoved = false, isSelected = selected == null) { pick(null) }
                options.forEach { option ->
                    FilterRow(option.name, option.isRemoved, option.id == selectedId) { pick(option.id) }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(name: String, isRemoved: Boolean, isSelected: Boolean, onClick: () -> Unit) {
    val tint = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(tint)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = MinRowHeight)
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
    ) {
        Text(name, style = MaterialTheme.typography.titleMedium)
        if (isRemoved) {
            Text(
                text = stringResource(Res.string.garden_filter_removed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GardenFilterPreview() {
    GardenTheme { GardenFilter(listOf(GardenOption(1, "Community plot")), selectedId = 1, onPick = {}) }
}
