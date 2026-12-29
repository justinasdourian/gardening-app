package com.gardeningapp

import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.openDevicePreferences
import com.gardeningapp.data.openPreferences
import com.gardeningapp.data.timing.SuggestionError
import com.gardeningapp.data.timing.TimingReply
import com.gardeningapp.notifications.FakeNotificationPermissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

internal fun temporaryFolder(): String = NSTemporaryDirectory() + NSUUID().UUIDString

/** A container on the files in a folder, which [close] lets another one open. */
internal class TestContainer(val container: AppContainer, private val scope: CoroutineScope) {
    suspend fun close() = scope.coroutineContext.job.cancelAndJoin()
}

internal fun testContainer(folder: String, database: GardenDatabase): TestContainer {
    val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    val container = AppContainer(
        database = database,
        preferences = openPreferences(folder, scope),
        devicePreferences = openDevicePreferences(folder, scope),
        notificationPermissions = FakeNotificationPermissions,
        timingClient = { _, _ -> TimingReply.Failed(SuggestionError.Offline) },
    )
    return TestContainer(container, scope)
}
