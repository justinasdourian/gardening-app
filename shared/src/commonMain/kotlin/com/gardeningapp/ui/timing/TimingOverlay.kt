package com.gardeningapp.ui.timing

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.zone_body
import com.gardeningapp.shared.resources.zone_get
import com.gardeningapp.shared.resources.zone_title
import com.gardeningapp.ui.components.ZoneSheet
import org.jetbrains.compose.resources.stringResource

/** The sheet that asks for her ZIP code the first time she wants a suggestion, or nothing. */
@Composable
fun TimingOverlay(timing: TimingState, callbacks: TimingCallbacks, modifier: Modifier = Modifier) {
    val form = timing.zoneForm ?: return
    ZoneSheet(
        title = stringResource(Res.string.zone_title),
        body = stringResource(Res.string.zone_body),
        buttonText = stringResource(Res.string.zone_get),
        form = form,
        callbacks = callbacks.zone,
        modifier = modifier,
    )
}
