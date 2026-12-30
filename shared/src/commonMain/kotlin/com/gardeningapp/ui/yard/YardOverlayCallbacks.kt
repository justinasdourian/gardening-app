package com.gardeningapp.ui.yard

import androidx.compose.runtime.Immutable

/** Everything the yard's sheets and dialogs can ask for, grouped so screens don't take a dozen lambdas. */
@Immutable
data class YardOverlayCallbacks(
    val onDismiss: () -> Unit,
    val onRenameChange: (String) -> Unit,
    val onRenameConfirm: () -> Unit,
    val onShowPlantings: () -> Unit,
    val onRemoveConfirm: () -> Unit,
    val onMoveBed: (gardenId: Long) -> Unit = {},
) {
    companion object {
        /** Does nothing. For previews and tests. */
        val None = YardOverlayCallbacks(
            onDismiss = {},
            onRenameChange = {},
            onRenameConfirm = {},
            onShowPlantings = {},
            onRemoveConfirm = {},
        )
    }
}
