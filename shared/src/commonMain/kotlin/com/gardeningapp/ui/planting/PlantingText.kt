package com.gardeningapp.ui.planting

import androidx.compose.runtime.Composable
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Sowing
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_size
import com.gardeningapp.shared.resources.bed_planting_description
import com.gardeningapp.shared.resources.bed_planting_description_no_variety
import com.gardeningapp.shared.resources.bed_planting_harvesting
import com.gardeningapp.shared.resources.planting_size_inches
import com.gardeningapp.shared.resources.tray_plant_planned
import com.gardeningapp.shared.resources.tray_planted_on
import com.gardeningapp.shared.resources.tray_sow_planned
import com.gardeningapp.shared.resources.tray_sown_on
import com.gardeningapp.ui.components.toShortDate
import com.gardeningapp.ui.components.toWholeNumber
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Units in one inch: areas are in eighths of an inch. */
private const val UNITS_PER_INCH = 8

/** The area's width and height in whole inches, width first. */
val BedArea.inches: Pair<Int, Int>
    get() = (width / UNITS_PER_INCH.toFloat()).roundToInt() to (height / UNITS_PER_INCH.toFloat()).roundToInt()

/** The variety then the crop, exactly as typed: "Nantes Carrot". */
val Planting.displayName: String get() = listOfNotNull(variety, cropName).joinToString(" ")

/** "28 × 44 in", the area's size, width first. */
@Composable
fun areaSizeText(area: BedArea): String {
    val (width, height) = area.inches
    return stringResource(Res.string.planting_size_inches, width, height)
}

/** "Sown May 3", "Planted May 3 · 6 plants", or the planned forms: "Planned to sow May 3". */
@Composable
fun plantingDateLine(planting: Planting, today: LocalDate): String {
    val date = planting.plantedDate.toShortDate(withYear = planting.plantedDate.year != today.year)
    val isPlanned = planting.isPlanned
    if (planting.sowing == Sowing.Sown) {
        return stringResource(if (isPlanned) Res.string.tray_sow_planned else Res.string.tray_sown_on, date)
    }
    val count = planting.plantCount ?: 1
    val plural = if (isPlanned) Res.plurals.tray_plant_planned else Res.plurals.tray_planted_on
    return pluralStringResource(plural, count, date, count.toWholeNumber())
}

/**
 * What a screen reader says for a planting: "Bean, Provider, Sown May 3, 28 by 44 inches". [drawnArea] is its area as
 * drawn on the map.
 */
@Composable
fun plantingDescription(planting: Planting, drawnArea: BedArea, today: LocalDate): String {
    val (width, height) = drawnArea.inches
    val size = stringResource(Res.string.a11y_size, width.toString(), height.toString())
    val dateLine = plantingDateLine(planting, today)
    val variety = planting.variety
    val description = if (variety == null) {
        stringResource(Res.string.bed_planting_description_no_variety, planting.cropName, dateLine, size)
    } else {
        stringResource(Res.string.bed_planting_description, planting.cropName, variety, dateLine, size)
    }
    val isHarvesting = !planting.isPlanned && planting.harvestStartedDate != null
    return if (isHarvesting) stringResource(Res.string.bed_planting_harvesting, description) else description
}
