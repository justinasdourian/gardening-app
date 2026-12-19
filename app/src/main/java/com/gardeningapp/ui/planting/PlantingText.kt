package com.gardeningapp.ui.planting

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.gardeningapp.R
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.components.toShortDate
import java.time.LocalDate
import kotlin.math.roundToInt

/** Units in one inch: areas are in eighths of an inch. */
private const val UNITS_PER_INCH = 8

/** The area's width and height in whole inches, width first. */
val BedArea.inches: Pair<Int, Int>
    get() = (width / UNITS_PER_INCH.toFloat()).roundToInt() to (height / UNITS_PER_INCH.toFloat()).roundToInt()

/** "28 × 44 in", the area's size, width first. */
@Composable
fun areaSizeText(area: BedArea): String {
    val (width, height) = area.inches
    return stringResource(R.string.planting_size_inches, width, height)
}

/** "Sown May 3", "Planted May 3 · 6 plants", or "Planned for May 3". */
@Composable
fun plantingDateLine(planting: Planting, today: LocalDate): String {
    val date = planting.plantedDate.toShortDate(withYear = planting.plantedDate.year != today.year)
    return when {
        planting.isPlanned(today) -> stringResource(R.string.tray_planned_for, date)

        planting.sowing == Sowing.Sown -> stringResource(R.string.tray_sown, date)

        else -> {
            val count = planting.plantCount ?: 1
            stringResource(
                R.string.tray_planted_on,
                date,
                pluralStringResource(R.plurals.tray_plant_count, count, count),
            )
        }
    }
}

/** What a screen reader says for a planting: "Bean, Provider, Sown May 3, 28 × 44 in". */
@Composable
fun plantingDescription(planting: Planting, today: LocalDate): String {
    val size = areaSizeText(planting.area)
    val dateLine = plantingDateLine(planting, today)
    val variety = planting.variety
    return if (variety == null) {
        stringResource(R.string.bed_planting_description_no_variety, planting.cropName, dateLine, size)
    } else {
        stringResource(R.string.bed_planting_description, planting.cropName, variety, dateLine, size)
    }
}
