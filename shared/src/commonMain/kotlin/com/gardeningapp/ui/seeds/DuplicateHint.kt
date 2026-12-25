package com.gardeningapp.ui.seeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_form_duplicate
import com.gardeningapp.shared.resources.packet_form_duplicate_description
import com.gardeningapp.shared.resources.packet_form_duplicate_year
import com.gardeningapp.shared.resources.packet_form_duplicates
import com.gardeningapp.shared.resources.packet_form_duplicates_description
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val ChevronIcon = strokeIcon("Open", "M9 6l6 6-6 6")
private val MinHeight = 48.dp

/**
 * "You already have this": the whole hint is one tap target that opens the packet, or with two or more
 * [matches] their list. Shows nothing without a match.
 */
@Composable
internal fun DuplicateHint(matches: List<SeedPacket>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val first = matches.firstOrNull() ?: return
    val name = first.variety ?: first.cropName
    val year = first.year
    val isList = matches.size > 1
    val text = when {
        isList -> pluralStringResource(Res.plurals.packet_form_duplicates, matches.size, matches.size, name)
        year != null -> stringResource(Res.string.packet_form_duplicate_year, year.toString(), name)
        else -> stringResource(Res.string.packet_form_duplicate, name)
    }
    val descriptionRes =
        if (isList) Res.string.packet_form_duplicates_description else Res.string.packet_form_duplicate_description
    val description = stringResource(descriptionRes, text)
    val colors = GardenTheme.colors
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = colors.noticeContainer,
        contentColor = colors.noticeContent,
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            role = Role.Button
            contentDescription = description
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            modifier = Modifier.heightIn(min = MinHeight).padding(Spacing.Medium),
        ) {
            Icon(InfoIcon, contentDescription = null, tint = colors.noticeIcon)
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Icon(ChevronIcon, contentDescription = null)
        }
    }
}

@Preview
@Composable
private fun DuplicateHintPreview() {
    GardenTheme { DuplicateHint(SeedsPreviewData.packets.take(1), onClick = {}) }
}
