package com.gardeningapp.ui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.ui.components.BackHandler
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.stringResource

/**
 * The app shell: the selected tab's screen over the tab bar. A tab that is switched away from keeps its saved
 * state, such as the map's zoom. [seeds] and [garden] hand the shell, through their first argument, the question
 * of whether the bar should be out of their way (see [com.gardeningapp.ui.components.HideTabBarWhile]). [garden] can ask for the To do tab. [todo] can ask for the map. [history] is told how often its tab was pressed and
 * can ask to edit a packet on the Seeds tab. [settings] covers the whole screen over the Garden or To do tab that
 * asked for it. [isOpeningPlanting] brings the map forward, such as from a notification.
 * See "App shell and tabs" in docs/decisions/screens.md.
 */
@Composable
fun GardenApp(
    seeds: @Composable (
        onTabBarHiddenProvide: (() -> Boolean) -> Unit,
        requestedEditId: Long?,
        onRequestClear: () -> Unit,
    ) -> Unit,
    garden: @Composable (
        onTabBarHiddenProvide: (() -> Boolean) -> Unit,
        onOpenTodo: () -> Unit,
        onOpenSettings: () -> Unit,
    ) -> Unit,
    todo: @Composable (onGoToGarden: () -> Unit, onOpenSettings: () -> Unit) -> Unit,
    history: @Composable (tabTaps: Int, onEditPacket: (packetId: Long) -> Unit) -> Unit,
    settings: @Composable (onClose: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    isOpeningPlanting: Boolean = false,
) {
    var tab by rememberSaveable { mutableStateOf(GardenTab.Garden) }
    var isHiddenByGarden by remember { mutableStateOf({ false }) }
    var isHiddenBySeeds by remember { mutableStateOf({ false }) }
    var historyTabTaps by rememberSaveable { mutableIntStateOf(0) }
    var requestedEditId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isSettingsOpen by rememberSaveable { mutableStateOf(false) }
    val stateHolder = rememberSaveableStateHolder()
    LaunchedEffect(isOpeningPlanting) {
        if (isOpeningPlanting) {
            tab = GardenTab.Garden
            isSettingsOpen = false
        }
    }
    BackHandler(isEnabled = tab != GardenTab.Garden) { tab = GardenTab.Garden }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // Each screen handles the system bars itself; the shell only makes room for the tab bar.
        contentWindowInsets = WindowInsets(),
        bottomBar = {
            val isHidden =
                (tab == GardenTab.Garden && isHiddenByGarden()) || (tab == GardenTab.Seeds && isHiddenBySeeds())
            if (!isHidden && !isSettingsOpen) {
                GardenTabBar(
                    selected = tab,
                    onSelect = {
                        if (it == GardenTab.History) historyTabTaps++
                        tab = it
                    },
                )
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (isSettingsOpen) {
                settings { isSettingsOpen = false }
                return@Box
            }
            stateHolder.SaveableStateProvider(tab.name) {
                when (tab) {
                    GardenTab.Seeds -> seeds({ isHiddenBySeeds = it }, requestedEditId) { requestedEditId = null }

                    GardenTab.Garden -> garden(
                        { isHiddenByGarden = it },
                        { tab = GardenTab.Todo },
                        { isSettingsOpen = true },
                    )

                    GardenTab.Todo -> todo({ tab = GardenTab.Garden }) { isSettingsOpen = true }

                    GardenTab.History -> history(historyTabTaps) {
                        requestedEditId = it
                        tab = GardenTab.Seeds
                    }
                }
            }
        }
    }
}

@Composable
private fun GardenTabBar(selected: GardenTab, onSelect: (GardenTab) -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            GardenTab.entries.forEach { tab ->
                val isSelected = tab == selected
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelect(tab) },
                    icon = { Icon(tab.icon, contentDescription = null) },
                    label = {
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            // Four labels share the width, so none may break mid-word at large text.
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onSurface,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                )
            }
        }
    }
}

@Preview
@Composable
private fun GardenAppPreview() {
    GardenTheme {
        GardenApp(
            seeds = { _, _, _ -> Text("Seeds") },
            garden = { _, _, _ -> Text("Map") },
            todo = { _, _ -> Text("To do") },
            history = { _, _ -> Text("History") },
            settings = { Text("Settings") },
        )
    }
}
