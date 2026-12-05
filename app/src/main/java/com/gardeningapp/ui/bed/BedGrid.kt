package com.gardeningapp.ui.bed

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

private val MaxSquareSize = 72.dp
private val SquareGap = 4.dp
private val SquareCornerRadius = 6.dp
private val SelectedOutlineWidth = 3.dp
private val FramePadding = 8.dp

/**
 * The bed in its wood frame, one cell per square. Squares grow up to 72dp and shrink so the
 * whole bed fits the space it's given.
 */
@Composable
fun BedGrid(
    bed: Bed,
    plantings: Map<Square, Planting>,
    today: LocalDate,
    selectedSquare: Square?,
    onSquareClick: (Square) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        val squareSize = squareSizeToFit(maxWidth, maxHeight, bed)
        Column(
            modifier = Modifier
                .clip(MaterialTheme.shapes.medium)
                .background(GardenTheme.colors.bedFrame)
                .padding(FramePadding),
            verticalArrangement = Arrangement.spacedBy(SquareGap),
        ) {
            for (row in 0 until bed.rowCount) {
                Row(horizontalArrangement = Arrangement.spacedBy(SquareGap)) {
                    for (column in 0 until bed.columnCount) {
                        val square = Square(row, column)
                        SquareCell(
                            square = square,
                            planting = plantings[square],
                            today = today,
                            isSelected = square == selectedSquare,
                            onClick = { onSquareClick(square) },
                            modifier = Modifier.size(squareSize),
                        )
                    }
                }
            }
        }
    }
}

private fun squareSizeToFit(maxWidth: Dp, maxHeight: Dp, bed: Bed): Dp {
    val byWidth = (maxWidth - FramePadding * 2 - SquareGap * (bed.columnCount - 1)) / bed.columnCount
    val byHeight = (maxHeight - FramePadding * 2 - SquareGap * (bed.rowCount - 1)) / bed.rowCount
    return min(MaxSquareSize, min(byWidth, byHeight))
}

@Composable
private fun SquareCell(
    square: Square,
    planting: Planting?,
    today: LocalDate,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(SquareCornerRadius)
    val label = squareLabel(square, planting, today)
    Box(
        modifier = modifier
            .clip(shape)
            .background(GardenTheme.colors.soil)
            .then(
                if (isSelected) {
                    Modifier.border(
                        SelectedOutlineWidth,
                        GardenTheme.colors.selectedSquare,
                        shape,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        if (planting != null) {
            CropTile(
                cropName = planting.cropName,
                tint = GardenTheme.colors.cropTint(planting.cropId),
                isPlanned = planting.isPlanned(today),
                cornerRadius = SquareCornerRadius,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Spoken label, e.g. "Garlic, planned, row 1, column 2". Rows and columns are one-based here. */
@Composable
private fun squareLabel(square: Square, planting: Planting?, today: LocalDate): String {
    val row = square.row + 1
    val column = square.column + 1
    return when {
        planting == null -> stringResource(R.string.square_empty, row, column)
        planting.isPlanned(today) -> stringResource(R.string.square_planned, planting.cropName, row, column)
        else -> stringResource(R.string.square_planted, planting.cropName, row, column)
    }
}

@Preview
@Composable
private fun BedGridPreview() {
    GardenTheme {
        BedGrid(
            bed = BedPreviewData.bed,
            plantings = BedPreviewData.plantings,
            today = BedPreviewData.today,
            selectedSquare = Square(2, 0),
            onSquareClick = {},
            modifier = Modifier.padding(Spacing.Large),
        )
    }
}
