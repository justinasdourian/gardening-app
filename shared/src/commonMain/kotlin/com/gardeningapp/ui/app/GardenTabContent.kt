package com.gardeningapp.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gardeningapp.notifications.PlantingLink
import com.gardeningapp.ui.yard.WelcomeStart
import com.gardeningapp.ui.yard.YardRoute

/**
 * The Garden tab: the yard map. [onTabBarHiddenProvide] lets the shell ask whether the tab bar should be out of the
 * way, while a tray is open over the map. [link] is a planting a notification asked for.
 */
@Composable
fun GardenTabContent(
    onTabBarHiddenProvide: (() -> Boolean) -> Unit,
    onLoad: () -> Unit,
    welcomeStart: WelcomeStart,
    onOpenTodo: () -> Unit,
    onOpenSettings: () -> Unit,
    link: PlantingLink?,
    onLinkOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onSwitchGarden: () -> Unit = {},
) {
    YardRoute(
        onTabBarHiddenProvide = onTabBarHiddenProvide,
        onLoad = onLoad,
        welcomeStart = welcomeStart,
        onOpenTodo = onOpenTodo,
        onOpenSettings = onOpenSettings,
        link = link,
        onLinkOpen = onLinkOpen,
        modifier = modifier,
        onSwitchGarden = onSwitchGarden,
    )
}
