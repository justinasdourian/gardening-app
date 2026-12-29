package com.gardeningapp.ui.scan

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/** CameraX and Android's camera permission. */
class AndroidPhoneCamera(context: Context) : PhoneCamera {
    override val exists: Boolean = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    @Composable
    override fun rememberPermission(onAnswer: (Boolean) -> Unit): CameraPermission {
        val context = LocalContext.current
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onAnswer)
        return remember(context, launcher) {
            object : CameraPermission {
                override val isAllowed: Boolean
                    get() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED

                override fun ask() = launcher.launch(Manifest.permission.CAMERA)

                override fun openSettings() {
                    val app = Uri.fromParts("package", context.packageName, null)
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app))
                }
            }
        }
    }

    @Composable
    override fun rememberCamera(): PacketCamera = rememberAndroidPacketCamera()
}
