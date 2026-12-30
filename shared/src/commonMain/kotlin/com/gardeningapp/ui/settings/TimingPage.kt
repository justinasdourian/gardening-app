package com.gardeningapp.ui.settings

import androidx.compose.runtime.Composable
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.settings_suggestions_line
import com.gardeningapp.shared.resources.settings_suggestions_switch
import com.gardeningapp.shared.resources.settings_zone
import com.gardeningapp.shared.resources.settings_zone_none
import com.gardeningapp.shared.resources.settings_zone_with_zip
import com.gardeningapp.shared.resources.zone_name
import org.jetbrains.compose.resources.stringResource

/** The Suggest timing switch, and while it is on, her zone. */
@Composable
internal fun TimingPage(state: SettingsUiState, callbacks: SettingsCallbacks) {
    ToggleRow(
        title = stringResource(Res.string.settings_suggestions_switch),
        line = stringResource(Res.string.settings_suggestions_line),
        isOn = state.isSuggestionsOn,
        onToggle = callbacks.onToggleSuggestions,
    )
    // With two gardens each has its own ZIP code, under Gardens.
    if (!state.isSuggestionsOn || state.gardenNames.size > 1) return
    val zone = state.zone
    val zipCode = state.zipCode
    LinkRow(
        title = stringResource(Res.string.settings_zone),
        line = when {
            zone == null -> stringResource(Res.string.settings_zone_none)
            zipCode == null -> stringResource(Res.string.zone_name, zone)
            else -> stringResource(Res.string.settings_zone_with_zip, zone, zipCode)
        },
        onClick = callbacks.onEditZone,
    )
}
