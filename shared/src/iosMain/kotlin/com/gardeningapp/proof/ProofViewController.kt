package com.gardeningapp.proof

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.ComposeUIViewController
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.applicationSupportFolder
import com.gardeningapp.data.openGardenDatabase
import com.gardeningapp.data.openPreferences
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.notification_harvest
import com.gardeningapp.shared.resources.notification_title
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import platform.UIKit.UIViewController

private const val BED_NAME = "Back fence"
private const val CROP_NAME = "Tomato"

private const val BED_ROWS = 8
private const val BED_COLUMNS = 4

private val repository by lazy {
    val folder = applicationSupportFolder()
    GardenRepository(openGardenDatabase(folder), openPreferences(folder))
}

/** The proof screen, for the Swift shell to show. */
fun proofViewController(): UIViewController = ComposeUIViewController {
    val beds by remember { repository.observeYard() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    val title = stringResource(Res.string.notification_title, CROP_NAME, BED_NAME)
    val body = stringResource(Res.string.notification_harvest)
    ProofScreen(
        bedName = beds.firstOrNull()?.name,
        onSave = {
            scope.launch {
                if (repository.observeYard().first().isEmpty()) {
                    repository.addBed(BED_NAME, BED_ROWS, BED_COLUMNS, BedPlacement(0, 0))
                }
            }
        },
        onNotify = { sendProofNotification(title, body) },
    )
}
