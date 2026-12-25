package com.gardeningapp.ui.planting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.notes_add
import com.gardeningapp.shared.resources.notes_card_empty
import com.gardeningapp.shared.resources.notes_edit
import com.gardeningapp.shared.resources.notes_title
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_LINES = 3

private val CardCorner = 12.dp

/** The planting's notes, cut to a few lines, that opens the notes editor when tapped. */
@Composable
fun NotesCard(notes: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val previewColor = if (notes == null) colors.onSurfaceVariant else colors.onSurface
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(containerColor = GardenTheme.colors.quietPanel),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.Large, vertical = Spacing.Medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.notes_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(if (notes == null) Res.string.notes_add else Res.string.notes_edit),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = notes ?: stringResource(Res.string.notes_card_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = previewColor,
                maxLines = PREVIEW_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun NotesCardPreview() {
    GardenTheme { NotesCard(notes = "Best tomato we grew. Split after heavy rain in August.", onClick = {}) }
}

@Preview
@Composable
private fun EmptyNotesCardPreview() {
    GardenTheme { NotesCard(notes = null, onClick = {}) }
}
