package com.gardeningapp.ui.harvests

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.planting.displayName
import kotlinx.datetime.LocalDate

/**
 * Shows the sheet for [sheet], or nothing. [planting] is the open form's, in the bed called [bedName], with its
 * [harvests]. [message] is shown on the sheet.
 */
@Composable
fun HarvestOverlay(
    sheet: HarvestSheet,
    planting: Planting?,
    bedName: String,
    harvests: List<Harvest>,
    today: LocalDate,
    callbacks: HarvestCallbacks,
    message: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (sheet !is HarvestSheet.Open || planting == null) return
    val form = sheet.form
    LogHarvestSheet(
        form = form,
        planting = planting,
        bedName = bedName,
        harvests = harvests,
        today = today,
        callbacks = callbacks,
        message = message,
        modifier = modifier,
    )
    if (sheet.isConfirmingDelete) {
        val isOnly = planting.isActive && planting.ownHarvestStartDate == null && harvests.size == 1
        DeleteHarvestDialog(
            date = harvests.firstOrNull { it.id == form.harvestId }?.date ?: form.date,
            onlyFrom = planting.displayName.takeIf { isOnly },
            today = today,
            onConfirm = callbacks.onDeleteConfirm,
            onKeep = callbacks.onDeleteKeep,
        )
    }
}
