package com.gardeningapp.ui.bed

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** Everything the bed's sheets and dialogs can ask for, grouped so screens don't take a dozen lambdas. */
@Immutable
data class BedOverlayCallbacks(
    val onDismiss: () -> Unit,
    val onEditClick: () -> Unit,
    val onClearClick: () -> Unit,
    val onCropNameChange: (String) -> Unit,
    val onVarietyChange: (String) -> Unit,
    val onPlantCountChange: (Int) -> Unit,
    val onPlantedDateChange: (LocalDate) -> Unit,
    val onFormCancel: () -> Unit,
    val onSave: () -> Unit,
    val onRemovedDateChange: (LocalDate) -> Unit,
    val onClearCancel: () -> Unit,
    val onClearConfirm: () -> Unit,
) {
    companion object {
        /** Does nothing. For previews and tests. */
        val None = BedOverlayCallbacks({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}
