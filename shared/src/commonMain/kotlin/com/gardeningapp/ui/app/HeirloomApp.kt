package com.gardeningapp.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.gardeningapp.AppContainer
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.notifications.PlantingLink
import com.gardeningapp.ui.history.HistoryRoute
import com.gardeningapp.ui.seeds.SeedsRoute
import com.gardeningapp.ui.settings.SettingsRoute
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.todo.TodoRoute
import com.gardeningapp.ui.yard.WelcomeStart

/**
 * The whole app, the same on both phones: every screen on [container]'s repositories. [link] is a planting a
 * notification asked for, and [onLinkOpen] says the map has opened it.
 */
@Composable
fun HeirloomApp(
    container: AppContainer,
    welcomeStart: WelcomeStart,
    modifier: Modifier = Modifier,
    onYardLoad: () -> Unit = {},
    link: PlantingLink? = null,
    onLinkOpen: () -> Unit = {},
) {
    CompositionLocalProvider(LocalAppContainer provides container) {
        GardenTheme {
            GardenApp(
                seeds = { onTabBarHiddenProvide, requestedEditId, onRequestClear ->
                    SeedsRoute(
                        onTabBarHiddenProvide = onTabBarHiddenProvide,
                        requestedEditId = requestedEditId,
                        onRequestClear = onRequestClear,
                    )
                },
                garden = { onTabBarHiddenProvide, onOpenTodo, onOpenSettings ->
                    GardenTabContent(
                        onTabBarHiddenProvide = onTabBarHiddenProvide,
                        onLoad = onYardLoad,
                        welcomeStart = welcomeStart,
                        onOpenTodo = onOpenTodo,
                        onOpenSettings = onOpenSettings,
                        link = link,
                        onLinkOpen = onLinkOpen,
                    )
                },
                todo = { onGoToGarden, onOpenSettings -> TodoRoute(onGoToGarden, onOpenSettings) },
                history = { tabTaps, onEditPacket -> HistoryRoute(tabTaps, onEditPacket) },
                settings = { onClose -> SettingsRoute(onClose) },
                modifier = modifier,
                isOpeningPlanting = link != null,
            )
        }
    }
}
