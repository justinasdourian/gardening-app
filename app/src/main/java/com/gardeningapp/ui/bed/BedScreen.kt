package com.gardeningapp.ui.bed

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

/** The home screen: the bed, plus whichever sheet or dialog [BedUiState.overlay] calls for. */
@Composable
fun BedScreen(
    state: BedUiState,
    onSquareClick: (Square) -> Unit,
    overlayCallbacks: BedOverlayCallbacks,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Spacing.Large),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.bed_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.Large),
            )
            val bed = state.bed ?: return@Column
            Text(
                text = bedSummary(state.plantings.values, bed.rowCount * bed.columnCount, state.today),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.Medium),
            )
            BedGrid(
                bed = bed,
                plantings = state.plantings,
                today = state.today,
                selectedSquare = state.selectedSquare,
                onSquareClick = onSquareClick,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = stringResource(R.string.bed_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = Spacing.Medium),
            )
        }
        // Sheets and dialogs open in their own windows, so where they sit in the tree doesn't matter.
        BedOverlay(state = state, callbacks = overlayCallbacks)
    }
}

@Composable
private fun bedSummary(plantings: Collection<Planting>, squareCount: Int, today: LocalDate): String {
    val plannedCount = plantings.count { it.isPlanned(today) }
    val plantedCount = plantings.size - plannedCount
    return if (plannedCount == 0) {
        pluralStringResource(R.plurals.bed_summary, squareCount, plantedCount, squareCount)
    } else {
        pluralStringResource(R.plurals.bed_summary_with_planned, squareCount, plantedCount, squareCount, plannedCount)
    }
}

@Preview
@Composable
private fun BedScreenPreview() {
    GardenTheme {
        BedScreen(
            state = BedUiState(
                bed = BedPreviewData.bed,
                plantings = BedPreviewData.plantings,
                today = BedPreviewData.today,
            ),
            onSquareClick = {},
            overlayCallbacks = BedOverlayCallbacks.None,
        )
    }
}
