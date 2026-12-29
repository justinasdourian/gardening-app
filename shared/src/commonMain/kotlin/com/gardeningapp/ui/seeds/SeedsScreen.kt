package com.gardeningapp.ui.seeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.CropNames
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.seeds_search
import com.gardeningapp.shared.resources.tab_seeds
import com.gardeningapp.ui.components.SearchField
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Every packet on hand, with search above the list. [onOpenPacket] opens a packet's sheet. [onAddPacket] opens the Add packet form with a crop already
 * typed in, or an empty one. [toast] is a message that sits above the tab bar for a moment.
 */
@Composable
fun SeedsScreen(
    state: SeedsUiState,
    onQueryChange: (String) -> Unit,
    onAddPacket: (crop: String) -> Unit,
    onOpenPacket: (packetId: Long) -> Unit,
    onOpenCrop: (cropId: Long) -> Unit,
    modifier: Modifier = Modifier,
    toast: String? = null,
    canScan: Boolean = false,
    onScan: () -> Unit = {},
) {
    // What these open would otherwise sit under the search field's keyboard.
    val focusManager = LocalFocusManager.current
    val scan = {
        focusManager.clearFocus()
        onScan()
    }
    val addPacket = { crop: String ->
        focusManager.clearFocus()
        onAddPacket(crop)
    }
    val openPacket = { packetId: Long ->
        focusManager.clearFocus()
        onOpenPacket(packetId)
    }
    val openCrop = { cropId: Long ->
        focusManager.clearFocus()
        onOpenCrop(cropId)
    }
    // The floating buttons would cover the results while she searches.
    var isSearching by remember { mutableStateOf(false) }
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.safeDrawingPadding()) {
            Column {
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.Large, vertical = Spacing.Medium),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
                ) {
                    Text(
                        text = stringResource(Res.string.tab_seeds),
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.padding(horizontal = Spacing.ExtraSmall),
                    )
                    if (state.hasPackets) {
                        SearchField(
                            query = state.query,
                            onQueryChange = onQueryChange,
                            placeholder = stringResource(Res.string.seeds_search),
                            modifier = Modifier.onFocusChanged { isSearching = it.isFocused },
                        )
                    }
                }
                when {
                    !state.isLoaded -> Unit

                    !state.hasPackets -> NoSeedsYet(canScan, scan, onAdd = { addPacket("") })

                    state.list.crops.isEmpty() && state.query.isNotBlank() ->
                        NoSeedsMatch(
                            query = state.query,
                            onAdd = { addPacket(CropNames.clean(state.query)) },
                            // The keyboard is up, and large text takes the offer below what it leaves.
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                        )

                    else -> SeedsList(state.list, openPacket, openCrop)
                }
            }
            if (state.hasPackets && !isSearching) {
                PacketButtons(
                    canScan = canScan,
                    onScan = scan,
                    onType = { addPacket("") },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.Large),
                )
            }
            if (toast != null) {
                SeedsToast(toast, Modifier.align(Alignment.BottomCenter).padding(bottom = SeedsToastBottom))
            }
        }
    }
}

@Preview
@Composable
private fun SeedsScreenPreview() {
    GardenTheme {
        SeedsScreen(state = SeedsPreviewData.state, onQueryChange = {
        }, onAddPacket = {}, onOpenPacket = {}, onOpenCrop = {})
    }
}

@Preview
@Composable
private fun EmptySeedsScreenPreview() {
    GardenTheme {
        SeedsScreen(state = SeedsUiState(isLoaded = true), onQueryChange = {
        }, onAddPacket = {}, onOpenPacket = {}, onOpenCrop = {})
    }
}

@Preview
@Composable
private fun NoMatchSeedsScreenPreview() {
    GardenTheme {
        SeedsScreen(
            state = SeedsPreviewData.state.copy(query = "okra", list = SeedList(emptyList(), hiddenUsedUp = 0)),
            onQueryChange = {},
            onAddPacket = {},
            onOpenPacket = {},
            onOpenCrop = {},
            toast = "Sungold 2026 added.",
        )
    }
}
