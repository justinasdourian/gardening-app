package com.gardeningapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import com.gardeningapp.data.applicationSupportFolder
import com.gardeningapp.data.currentDateTime
import com.gardeningapp.data.openDevicePreferences
import com.gardeningapp.data.openGardenDatabase
import com.gardeningapp.data.openPreferences
import com.gardeningapp.data.scan.ApplePacketReader
import com.gardeningapp.data.timing.HttpTimingClient
import com.gardeningapp.notifications.AppleNotifications
import com.gardeningapp.notifications.DefaultsKeptTaps
import com.gardeningapp.notifications.IosNotificationPermissions
import com.gardeningapp.notifications.IosReminderNotifications
import com.gardeningapp.notifications.NotificationResponder
import com.gardeningapp.notifications.PlantingLink
import com.gardeningapp.ui.app.LaunchedApp
import com.gardeningapp.ui.components.CropDrawings
import com.gardeningapp.ui.components.Lock
import com.gardeningapp.ui.components.StatusIconClaims
import com.gardeningapp.ui.scan.AvCameraSource
import com.gardeningapp.ui.scan.IosCameraSource
import com.gardeningapp.ui.scan.IosPhoneCamera
import com.gardeningapp.ui.scan.PacketScanning
import io.ktor.client.engine.darwin.Darwin
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskInvalid
import platform.UIKit.UIViewController

/**
 * The one set of everything the screens and the notification buttons share, since the database must only be opened
 * once. The Swift shell calls in through the functions below.
 */
private object IosApp {
    /** A planting a notification asked for, until the map opens it. */
    var link by mutableStateOf<PlantingLink?>(null)

    var debugDelaySeconds = 0

    var cameraSource: IosCameraSource? = null

    /** Debug builds use the service's test copy. */
    @OptIn(ExperimentalNativeApi::class)
    private fun timingUrl() =
        if (Platform.isDebugBinary) "https://api-dev.heirloomgarden.app" else "https://api.heirloomgarden.app"

    private val phone by lazy { AppleNotifications(debugDelaySeconds) }

    val container: AppContainer by lazy {
        val folder = applicationSupportFolder()
        AppContainer(
            database = openGardenDatabase(folder),
            preferences = openPreferences(folder),
            devicePreferences = openDevicePreferences(folder),
            notificationPermissions = IosNotificationPermissions(phone) { notifications.sync() },
            timingClient = HttpTimingClient(Darwin.create(), timingUrl()),
            scanning = PacketScanning(ApplePacketReader(), IosPhoneCamera(cameraSource ?: AvCameraSource())),
        )
    }

    val notifications: IosReminderNotifications by lazy {
        IosReminderNotifications(phone, DefaultsKeptTaps(), { container }, ::currentDateTime, ::keepAwake)
    }

    // The center only holds its delegate weakly.
    val responder by lazy { NotificationResponder(notifications, ::keepAwake) { link = it } }

    private var isWatching = false

    /** Keeps notifications in step while the app has a screen. */
    fun watch() {
        if (isWatching) return
        isWatching = true
        MainScope().launch { notifications.keepInSync() }
    }

    private fun keepAwake(): () -> Unit {
        val application = UIApplication.sharedApplication
        // iOS's call that time is up, on the main thread, and the work, on another, may both end it.
        val lock = Lock()
        var task = UIBackgroundTaskInvalid
        val end = {
            lock.withLock {
                if (task != UIBackgroundTaskInvalid) application.endBackgroundTask(task)
                task = UIBackgroundTaskInvalid
            }
        }
        lock.withLock { task = application.beginBackgroundTaskWithName("reminders", end) }
        return end
    }
}

/**
 * Sets up the notification buttons. The app must call it before it finishes launching. [debugDelaySeconds] is zero
 * outside tests, and above that shows scheduled notifications that soon.
 */
fun startNotifications(debugDelaySeconds: Int) {
    IosApp.debugDelaySeconds = debugDelaySeconds
    IosApp.responder.register()
}

/** Takes pictures from [source] instead of the camera. For the debug app's sample camera, before the app shows. */
fun useCameraSource(source: IosCameraSource) {
    IosApp.cameraSource = source
}

/**
 * The app, for the Swift shell to show. The shell owns the status bar, and hears through [onStatusIconsChange]
 * when its icons should turn white or dark again.
 */
fun gardenViewController(onStatusIconsChange: (areWhite: Boolean) -> Unit): UIViewController {
    // Read before the first screen needs them. Not earlier: a notification button has no use for them.
    MainScope().launch(Dispatchers.IO) { CropDrawings.get() }
    IosApp.watch()
    val claims = StatusIconClaims(onStatusIconsChange)
    return ComposeUIViewController {
        LaunchedApp(
            container = IosApp.container,
            claims = claims,
            link = IosApp.link,
            onLinkOpen = { IosApp.link = null },
        )
    }
}

/** The app came to the front, when the permission or the clock may have changed. */
fun appDidBecomeActive() {
    MainScope().launch { IosApp.notifications.onFront() }
}
