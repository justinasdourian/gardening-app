package com.gardeningapp.data

import com.gardeningapp.notifications.NotificationStore
import com.gardeningapp.temporaryFolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey

@OptIn(ExperimentalForeignApi::class)
class GardenFilesTest {
    private val folder = temporaryFolder()

    /** Runs [block] on both settings files, then stops their coroutines so they can be opened again. */
    private suspend fun <T> withStore(block: suspend (NotificationStore) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val result = block(NotificationStore(openPreferences(folder, scope), openDevicePreferences(folder, scope)))
        scope.coroutineContext.job.cancelAndJoin()
        return result
    }

    @Test
    fun `both settings files read back what was saved`() = runBlocking {
        val day = LocalDate(2026, 7, 6)
        withStore {
            it.setOn(false)
            it.setLastRun(day)
        }

        withStore {
            assertFalse(it.isOn.first())
            assertEquals(day, it.lastRun())
        }
    }

    @Test
    fun `only the notification history is left out of iCloud Backup`() = runBlocking {
        NSFileManager.defaultManager.createDirectoryAtPath(folder, true, null, null)
        withStore { it.markAsked() }

        assertTrue(isLeftOutOfBackup("$folder/no_backup"))
        assertFalse(isLeftOutOfBackup(folder))
    }

    private fun isLeftOutOfBackup(path: String): Boolean {
        val values = NSURL.fileURLWithPath(path, isDirectory = true)
            .resourceValuesForKeys(listOf(NSURLIsExcludedFromBackupKey), error = null)
        return (values?.get(NSURLIsExcludedFromBackupKey) as? NSNumber)?.boolValue == true
    }
}
