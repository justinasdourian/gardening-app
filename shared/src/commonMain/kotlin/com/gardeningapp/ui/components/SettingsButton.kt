package com.gardeningapp.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.settings
import org.jetbrains.compose.resources.stringResource

private val CogIcon = strokeIcon(
    "Settings",
    "M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83" +
        "l-.06-.06a1.65 1.65 0 0 0-2.8 1.17V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 7.3 19.7l-.06.06" +
        "a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0-1.17-2.8H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 7.3" +
        "l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 2.8-1.17V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 " +
        "2.8 1.17l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0 1.17 2.8H21a2 2 0 0 1 0 4h-.09" +
        "a1.65 1.65 0 0 0-1.51 1z",
)

/** The cog in the Garden and To do headers that opens Settings. */
@Composable
fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(CogIcon, contentDescription = stringResource(Res.string.settings), tint = tint)
    }
}
