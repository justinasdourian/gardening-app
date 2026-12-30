package com.gardeningapp.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import okio.Path.Companion.toPath
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask
import platform.Foundation.numberWithBool

// The garden's files on an iPhone. Moving one later would be hard, so they live in Application Support, which iOS
// never empties and the user never sees. The names are Android's.

/** The Application Support folder, created if it isn't there yet. */
@OptIn(ExperimentalForeignApi::class)
internal fun applicationSupportFolder(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(url?.path) { "No Application Support folder" }
}

/** Opens `garden.db` in [folder], creating it if it isn't there. iPhones started at version 8. */
internal fun openGardenDatabase(folder: String): GardenDatabase =
    Room.databaseBuilder<GardenDatabase>(name = "$folder/${GardenDatabase.NAME}")
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(MIGRATION_8_9, MIGRATION_9_10)
        .build()

/** Her settings, in [folder]. Open each file only once while [scope] is active. */
internal fun openPreferences(folder: String, scope: CoroutineScope = preferencesScope()): DataStore<Preferences> =
    preferencesAt("$folder/heirloom.preferences_pb", scope)

/**
 * What happened on this phone, such as when it last notified, in a part of [folder] that iCloud Backup leaves out.
 * The whole folder is left out because saving replaces the file, which would drop a mark on the file itself.
 */
internal fun openDevicePreferences(folder: String, scope: CoroutineScope = preferencesScope()): DataStore<Preferences> =
    preferencesAt("${folderLeftOutOfBackup("$folder/no_backup")}/notifications.preferences_pb", scope)

private fun preferencesScope() = CoroutineScope(Dispatchers.IO + SupervisorJob())

private fun preferencesAt(path: String, scope: CoroutineScope): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(scope = scope) { path.toPath() }

@OptIn(ExperimentalForeignApi::class)
private fun folderLeftOutOfBackup(path: String): String {
    NSFileManager.defaultManager.createDirectoryAtPath(
        path,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    val isMarked = NSURL.fileURLWithPath(path, isDirectory = true).setResourceValue(
        NSNumber.numberWithBool(true),
        forKey = NSURLIsExcludedFromBackupKey,
        error = null,
    )
    check(isMarked) { "Can't leave $path out of backups" }
    return path
}
