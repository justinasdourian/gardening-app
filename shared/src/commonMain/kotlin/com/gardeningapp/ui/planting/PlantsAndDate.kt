package com.gardeningapp.ui.planting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Sowing
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.form_date_planned
import com.gardeningapp.shared.resources.form_date_planned_tomorrow
import com.gardeningapp.shared.resources.form_fewer_plants
import com.gardeningapp.shared.resources.form_more_plants
import com.gardeningapp.shared.resources.form_planting_date
import com.gardeningapp.shared.resources.form_plants
import com.gardeningapp.ui.components.DateField
import com.gardeningapp.ui.components.StepperField
import com.gardeningapp.ui.components.relativeDay
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val StepperWidth = 148.dp

/** From this font scale up the date gets the whole width, so it shows its year. */
private const val STACK_FROM_FONT_SCALE = 1.5f

@Composable
internal fun PlantsAndDate(
    form: PlantingForm,
    today: LocalDate,
    onPlantCountChange: (Int) -> Unit,
    onPlantedDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isStacked = LocalDensity.current.fontScale >= STACK_FROM_FONT_SCALE
    // One layout at every text size: the date field keeps its open picker when the size changes.
    // Top-aligned so the hint under the date never pushes the two boxes out of line.
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Large),
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
        maxItemsInEachRow = if (isStacked) 1 else 2,
    ) {
        if (form.hasPlantCount) {
            StepperField(
                label = stringResource(Res.string.form_plants),
                value = form.plantCount,
                range = 1..Int.MAX_VALUE,
                lessDescription = stringResource(Res.string.form_fewer_plants),
                moreDescription = stringResource(Res.string.form_more_plants),
                onValueChange = onPlantCountChange,
                modifier = Modifier.width(StepperWidth),
            )
        }
        DateField(
            label = stringResource(Res.string.form_planting_date),
            date = form.plantedDate,
            onDateChange = onPlantedDateChange,
            hint = plantingDateHint(form.plantedDate, today),
            latestDate = form.latestDate,
            // A text field asks for 280 dp by itself, which would wrap it under Plants. Its width of 0 is what
            // the row asks before wrapping; the weight then gives it what is left.
            modifier = if (isStacked) Modifier.fillMaxWidth() else Modifier.weight(1f).width(0.dp),
        )
    }
}

/** "4 days ago", "Today", "Planned · tomorrow" or "Planned · in 21 days". */
@Composable
private fun plantingDateHint(plantedDate: LocalDate, today: LocalDate): String {
    val daysAhead = daysBetween(today, plantedDate)
    return when {
        daysAhead == 1 -> stringResource(Res.string.form_date_planned_tomorrow)
        daysAhead > 1 -> pluralStringResource(Res.plurals.form_date_planned, daysAhead, daysAhead.toWholeNumber())
        else -> relativeDay(plantedDate, today)
    }
}

@Preview
@Composable
private fun PlantsAndDatePreview() {
    GardenTheme {
        val form =
            PlantingForm(
                bedId = 1,
                bedName = "Bed 2",
                area = BedArea(0, 0, 96, 96),
                editingPlantingId = null,
                plantedDate = PlantingPreviewData.today,
            )
        PlantsAndDate(form.copy(sowing = Sowing.Planted), PlantingPreviewData.today, {}, {})
    }
}
