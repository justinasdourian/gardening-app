package com.gardeningapp.proof

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.notification_harvest
import com.gardeningapp.shared.resources.notification_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSHomeDirectory
import platform.UIKit.UIViewController

private const val BED_NAME = "Back fence"
private const val CROP_NAME = "Tomato"

private val database by lazy { openProofDatabase(NSHomeDirectory() + "/Documents/proof.db") }

/** The proof screen, for the Swift shell to show. */
fun proofViewController(): UIViewController = ComposeUIViewController {
    var bedName by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val title = stringResource(Res.string.notification_title, CROP_NAME, BED_NAME)
    val body = stringResource(Res.string.notification_harvest)
    LaunchedEffect(Unit) { bedName = database.beds().savedBed()?.name }
    ProofScreen(
        bedName = bedName,
        onSave = {
            scope.launch {
                database.beds().save(ProofBed(name = BED_NAME))
                bedName = database.beds().savedBed()?.name
            }
        },
        onNotify = { sendProofNotification(title, body) },
    )
}
