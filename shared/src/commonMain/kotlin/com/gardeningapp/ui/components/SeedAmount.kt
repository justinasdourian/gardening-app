package com.gardeningapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.seeds_amount_empty
import com.gardeningapp.shared.resources.seeds_amount_full
import com.gardeningapp.shared.resources.seeds_amount_low
import com.gardeningapp.shared.resources.seeds_amount_some
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.StringResource

private val SeedWidth = 6.dp
private val SeedHeight = 10.dp
private val SeedBorder = 1.5.dp
private const val SEED_TILT_DEGREES = -25f
private const val SEED_COUNT = 3

/** The level word for [amount], such as "Some". */
val SeedAmount.labelRes: StringResource
    get() = when (this) {
        SeedAmount.Full -> Res.string.seeds_amount_full
        SeedAmount.Some -> Res.string.seeds_amount_some
        SeedAmount.Low -> Res.string.seeds_amount_low
        SeedAmount.Empty -> Res.string.seeds_amount_empty
    }

private val SeedAmount.filledSeeds: Int
    get() = when (this) {
        SeedAmount.Full -> SEED_COUNT
        SeedAmount.Some -> 2
        SeedAmount.Low -> 1
        SeedAmount.Empty -> 0
    }

/** Three Cedar seeds, filled for how much is left. Decorative: the level word always sits beside it. */
@Composable
fun SeedAmountIcon(amount: SeedAmount, modifier: Modifier = Modifier) {
    val cedar = GardenTheme.colors.bedFrame
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(SEED_COUNT) { index ->
            Canvas(modifier = Modifier.size(SeedWidth, SeedHeight)) {
                val border = SeedBorder.toPx()
                val radius = CornerRadius(size.width / 2, size.height / 2)
                rotate(SEED_TILT_DEGREES) {
                    if (index < amount.filledSeeds) {
                        drawRoundRect(cedar, size = size, cornerRadius = radius)
                    } else {
                        drawRoundRect(
                            cedar,
                            topLeft = Offset(border / 2, border / 2),
                            size = Size(size.width - border, size.height - border),
                            cornerRadius = radius,
                            style = Stroke(border),
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun SeedAmountIconPreview() {
    GardenTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            SeedAmount.entries.forEach { SeedAmountIcon(it) }
        }
    }
}
