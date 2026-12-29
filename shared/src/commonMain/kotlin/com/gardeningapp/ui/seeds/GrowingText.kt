package com.gardeningapp.ui.seeds

import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GrowingInfo

/** One growing-info field of the packet form. */
enum class GrowingField { DaysToMaturity, DaysToEmerge, PlantingDepth, Spacing }

/** The growing-info fields as typed. Days stay text until Save, like the year. */
data class GrowingText(
    val daysToMaturity: String = "",
    val daysToEmerge: String = "",
    val plantingDepth: String = "",
    val spacing: String = "",
) {
    fun with(field: GrowingField, text: String): GrowingText = when (field) {
        GrowingField.DaysToMaturity -> copy(daysToMaturity = text)
        GrowingField.DaysToEmerge -> copy(daysToEmerge = text)
        GrowingField.PlantingDepth -> copy(plantingDepth = text)
        GrowingField.Spacing -> copy(spacing = text)
    }

    fun toGrowingInfo(): GrowingInfo = GrowingInfo(
        daysToMaturity = DayRange.parse(daysToMaturity),
        daysToEmerge = DayRange.parse(daysToEmerge),
        plantingDepth = plantingDepth,
        spacing = spacing,
    )
}

fun GrowingInfo.toText(): GrowingText = GrowingText(
    daysToMaturity = daysToMaturity?.format().orEmpty(),
    daysToEmerge = daysToEmerge?.format().orEmpty(),
    plantingDepth = plantingDepth.orEmpty(),
    spacing = spacing.orEmpty(),
)
