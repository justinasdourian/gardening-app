package com.gardeningapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Background and text color for one crop's squares. */
@Immutable
data class CropTint(val container: Color, val content: Color)

/** Colors the bed needs beyond Material's color scheme. */
@Immutable
data class GardenColors(
    val bedFrame: Color,
    val soil: Color,
    val selectedSquare: Color,
    val mapBackground: Color,
    /** A card that sits quietly on a white sheet, such as the notes card. */
    val quietPanel: Color,
    /** The dots of the yard map's one-foot grid. */
    val mapDot: Color,
    /** The yard map's background and dots while a bed is being edited, tinted so the mode reads at a glance. */
    val editMapBackground: Color,
    val editMapDot: Color,
    val editHeader: Color,
    /** A notice laid over the map, such as the one counting squares left to clear. */
    val noticeContainer: Color,
    val noticeContent: Color,
    val cropTints: List<CropTint>,
) {
    /**
     * A crop's tint, keyed on its id so a crop keeps its color for life and the first
     * [cropTints] size crops all differ. Ids start at 1.
     */
    fun cropTint(cropId: Long): CropTint = cropTints[Math.floorMod(cropId - 1, cropTints.size.toLong()).toInt()]
}
