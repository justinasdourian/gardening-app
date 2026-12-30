package com.gardeningapp.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.AppContainer
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.notifications.PlantingLink
import com.gardeningapp.ui.account.AccountOverlay
import com.gardeningapp.ui.account.AccountViewModel
import com.gardeningapp.ui.components.LocalPhoneVersion
import com.gardeningapp.ui.gardens.GardensRoute
import com.gardeningapp.ui.gardens.GardensViewModel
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
            val gardens: GardensViewModel = viewModel(factory = GardensViewModel.factory(container))
            val gardenState by gardens.uiState.collectAsStateWithLifecycle()
            var barTaps by rememberSaveable { mutableIntStateOf(0) }
            var isInSettings by remember { mutableStateOf(false) }
            val account: AccountViewModel = viewModel(factory = AccountViewModel.factory(container))
            val accountState by account.uiState.collectAsStateWithLifecycle()
            var isYardLoaded by remember { mutableStateOf(false) }
            val currentOnYardLoad by rememberUpdatedState(onYardLoad)
            LaunchedEffect(Unit) { account.open(isFromNotification = link != null) }
            LifecycleResumeEffect(account) {
                account.resumed()
                onPauseOrDispose {}
            }
            // The splash stays until the app knows whether it opens with an account offer.
            LaunchedEffect(isYardLoaded, accountState.isDecided) {
                if (isYardLoaded && accountState.isDecided) currentOnYardLoad()
            }
            // A notification's planting opens with nothing over the map but what she is typing.
            LaunchedEffect(link) { if (link != null) gardens.closeUnlessTyping() }
            LaunchedEffect(gardenState.isShowingMap) { if (gardenState.isShowingMap) gardens.mapShown() }
            CompositionLocalProvider(LocalPhoneVersion provides accountState.phoneVersion) {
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
                            onLoad = { isYardLoaded = true },
                            // The welcome waits under the offer.
                            welcomeStart = welcomeStart.takeIf { accountState.offer == null }
                                ?: WelcomeStart.WaitForSplash,
                            onOpenTodo = {
                                barTaps++
                                onOpenTodo()
                            },
                            onOpenSettings = onOpenSettings,
                            link = link,
                            onLinkOpen = onLinkOpen,
                            onSwitchGarden = gardens::openList,
                        )
                    },
                    todo = { onGoToGarden, onOpenSettings ->
                        TodoRoute(onGoToGarden, onOpenSettings, barTaps = barTaps)
                    },
                    history = { tabTaps, onEditPacket -> HistoryRoute(tabTaps, onEditPacket) },
                    settings = { onClose ->
                        DisposableEffect(Unit) {
                            isInSettings = true
                            onDispose { isInSettings = false }
                        }
                        SettingsRoute(onClose, onOpenGardens = gardens::openList)
                    },
                    modifier = modifier,
                    isOpeningPlanting = link != null || gardenState.isShowingMap,
                )
            }
            GardensRoute(gardens, isFromSettings = isInSettings)
            AccountOverlay(accountState, account)
        }
    }
}
