package com.gardeningapp.ui.components

import androidx.compose.runtime.Immutable

/** Everything the ZIP code sheet can ask for. */
@Immutable
data class ZoneCallbacks(
    val onZipChange: (String) -> Unit,
    val onPickerOpen: () -> Unit,
    val onPick: (zone: String) -> Unit,
    val onPickerClose: () -> Unit,
    val onSave: () -> Unit,
    val onDismiss: () -> Unit,
) {
    companion object {
        /** Does nothing. For previews and tests. */
        val None = ZoneCallbacks({}, {}, {}, {}, {}, {})
    }
}
