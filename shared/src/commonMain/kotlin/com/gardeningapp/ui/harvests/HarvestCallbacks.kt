package com.gardeningapp.ui.harvests

import androidx.compose.runtime.Immutable
import com.gardeningapp.data.Harvest
import kotlinx.datetime.LocalDate

/** Everything the harvest sheet, and the places that open it, can ask for. */
@Immutable
data class HarvestCallbacks(
    val onLog: (plantingId: Long) -> Unit,
    val onEdit: (Harvest) -> Unit,
    val onDismiss: () -> Unit,
    val onDateChange: (LocalDate) -> Unit,
    val onDetailsChange: (String) -> Unit,
    val onClearingChange: (Boolean) -> Unit,
    val onSave: () -> Unit,
    val onDeleteClick: () -> Unit,
    val onDeleteKeep: () -> Unit,
    val onDeleteConfirm: () -> Unit,
) {
    companion object {
        fun of(harvests: HarvestEditor) = HarvestCallbacks(
            onLog = harvests::log,
            onEdit = harvests::edit,
            onDismiss = harvests::dismiss,
            onDateChange = harvests::changeDate,
            onDetailsChange = harvests::changeDetails,
            onClearingChange = harvests::setClearing,
            onSave = harvests::save,
            onDeleteClick = harvests::askDelete,
            onDeleteKeep = harvests::keep,
            onDeleteConfirm = harvests::delete,
        )

        /** Does nothing. For previews and tests. */
        val None = HarvestCallbacks(
            onLog = {},
            onEdit = {},
            onDismiss = {},
            onDateChange = {},
            onDetailsChange = {},
            onClearingChange = {},
            onSave = {},
            onDeleteClick = {},
            onDeleteKeep = {},
            onDeleteConfirm = {},
        )
    }
}
