package com.gardeningapp.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gardeningapp.ui.yard.WelcomeStart
import com.gardeningapp.ui.yard.YardRoute

/**
 * The Garden tab: the yard map. [onTabBarHiddenChange] says whether the tab bar should be out of the way, while a tray
 * is open over the map.
 */
@Composable
fun GardenTabContent(
    onTabBarHiddenChange: (Boolean) -> Unit,
    onLoad: () -> Unit,
    welcomeStart: WelcomeStart,
    onOpenTodo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    YardRoute(
        onTabBarHiddenChange = onTabBarHiddenChange,
        onLoad = onLoad,
        welcomeStart = welcomeStart,
        onOpenTodo = onOpenTodo,
        modifier = modifier,
    )
}
