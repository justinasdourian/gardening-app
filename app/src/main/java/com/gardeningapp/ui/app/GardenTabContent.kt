package com.gardeningapp.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.gardeningapp.ui.bed.BedRoute
import com.gardeningapp.ui.yard.WelcomeStart
import com.gardeningapp.ui.yard.YardRoute

/**
 * The Garden tab: the yard map, or the close-up of the bed that was tapped on it. Each keeps its own saved state, so
 * going back from a close-up returns to the map at the zoom it was left. [onTabBarHiddenChange] says whether the
 * tab bar should be out of the way: while a bed is being edited or a close-up is open.
 */
@Composable
fun GardenTabContent(
    onTabBarHiddenChange: (Boolean) -> Unit,
    onLoad: () -> Unit,
    welcomeStart: WelcomeStart,
    modifier: Modifier = Modifier,
) {
    var openBedId by rememberSaveable { mutableStateOf<Long?>(null) }
    val stateHolder = rememberSaveableStateHolder()
    val bedId = openBedId
    val currentHiddenChange by rememberUpdatedState(onTabBarHiddenChange)
    LaunchedEffect(bedId) { if (bedId != null) currentHiddenChange(true) }
    if (bedId == null) {
        stateHolder.SaveableStateProvider(MAP_KEY) {
            YardRoute(
                onEditingChange = onTabBarHiddenChange,
                onBedOpen = { openBedId = it },
                onLoad = onLoad,
                welcomeStart = welcomeStart,
                modifier = modifier,
            )
        }
    } else {
        stateHolder.SaveableStateProvider("$BED_KEY$bedId") {
            BedRoute(bedId = bedId, onBack = { openBedId = null }, modifier = modifier)
        }
    }
}

private const val MAP_KEY = "map"
private const val BED_KEY = "bed"
