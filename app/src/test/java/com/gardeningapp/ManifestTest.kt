package com.gardeningapp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertContains
import kotlin.test.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ManifestTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val info = context.packageManager.getPackageInfo(
        context.packageName,
        PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES,
    )

    @Test
    fun `the app can go online`() {
        assertContains(info.requestedPermissions.orEmpty().toList(), Manifest.permission.INTERNET)
    }

    @Test
    fun `ML Kit has no service to send its usage reports with`() {
        val senders = info.services.orEmpty().map { it.name }.filter { it.endsWith("TransportBackendDiscovery") }

        assertEquals(emptyList(), senders)
    }
}
