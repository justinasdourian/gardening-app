package com.gardeningapp

import androidx.compose.ui.window.ComposeUIViewController
import com.gardeningapp.data.applicationSupportFolder
import com.gardeningapp.data.openDevicePreferences
import com.gardeningapp.data.openGardenDatabase
import com.gardeningapp.data.openPreferences
import com.gardeningapp.notifications.IosNotificationPermissions
import com.gardeningapp.ui.app.HeirloomApp
import com.gardeningapp.ui.components.CropDrawings
import com.gardeningapp.ui.yard.WelcomeStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.UIKit.UIViewController

// Scanning comes in PR 8, so there is no scanner yet.
private val container by lazy {
    val folder = applicationSupportFolder()
    // Read before the first screen needs them.
    MainScope().launch(Dispatchers.Default) { CropDrawings.get() }
    AppContainer(
        database = openGardenDatabase(folder),
        preferences = openPreferences(folder),
        devicePreferences = openDevicePreferences(folder),
        notificationPermissions = IosNotificationPermissions(),
    )
}

/** The app, for the Swift shell to show. */
fun gardenViewController(): UIViewController = ComposeUIViewController {
    HeirloomApp(container, welcomeStart = WelcomeStart.Play)
}
