package com.gardeningapp.ui.settings

import androidx.compose.runtime.Composable
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.settings_harvest_basket
import com.gardeningapp.shared.resources.settings_harvest_basket_line
import org.jetbrains.compose.resources.stringResource

/** The switches for what moves on screen. */
@Composable
internal fun AnimationsPage(state: SettingsUiState, callbacks: SettingsCallbacks) {
    ToggleRow(
        title = stringResource(Res.string.settings_harvest_basket),
        line = stringResource(Res.string.settings_harvest_basket_line),
        isOn = state.isHarvestBasketOn,
        onToggle = callbacks.onToggleHarvestBasket,
    )
}
