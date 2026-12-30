package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.Garden
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.bed_move_full
import com.gardeningapp.shared.resources.bed_move_title
import com.gardeningapp.ui.components.ReminderSheetFrame
import com.gardeningapp.ui.gardens.GardenRow
import com.gardeningapp.ui.gardens.GardenSummary
import com.gardeningapp.ui.gardens.gardenLine
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.stringResource

/** The other gardens a bed can move to. A full one can't be picked. */
@Composable
fun MoveBedSheet(
    bedName: String,
    gardens: List<GardenSummary>,
    onPick: (gardenId: Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReminderSheetFrame(
        title = stringResource(Res.string.bed_move_title, bedName),
        subtitle = null,
        onDismiss = onDismiss,
        message = {},
        modifier = modifier,
    ) {
        Column {
            gardens.forEach { summary ->
                val isFull = summary.beds.size >= GardenRepository.MAX_BEDS
                GardenRow(
                    summary = summary,
                    line = if (isFull) stringResource(Res.string.bed_move_full) else gardenLine(summary),
                    onClick = { onPick(summary.garden.id) },
                    isEnabled = !isFull,
                )
            }
        }
    }
}

@Preview
@Composable
private fun MoveBedSheetPreview() {
    val garden = GardenSummary(Garden(2, "Community plot", null, null), emptyList(), emptyList())
    GardenTheme {
        MoveBedSheet("Bed 1", listOf(garden), onPick = {}, onDismiss = {})
    }
}
