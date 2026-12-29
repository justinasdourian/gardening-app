package com.gardeningapp.ui.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import com.gardeningapp.data.scan.PacketPhoto
import com.gardeningapp.ui.components.SystemBarIcons
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

/** The longer side of the frame shown until the photo arrives. */
private const val FRAME_PIXELS = 240

/** [PhoneCamera] over an [IosCameraSource]. */
class IosPhoneCamera(private val source: IosCameraSource) : PhoneCamera {
    override val exists: Boolean get() = source.hasCamera

    @Composable
    override fun rememberPermission(onAnswer: (Boolean) -> Unit): CameraPermission {
        val latest by rememberUpdatedState(onAnswer)
        return remember {
            object : CameraPermission {
                override val isAllowed: Boolean get() = source.isAllowed

                override fun ask() = source.ask { latest(it) }

                override fun openSettings() {
                    val settings = NSURL(string = UIApplicationOpenSettingsURLString)
                    UIApplication.sharedApplication.openURL(settings, emptyMap<Any?, Any>(), null)
                }
            }
        }
    }

    @Composable
    override fun rememberCamera(): PacketCamera {
        val camera = remember { source.openCamera() }
        DisposableEffect(camera) {
            camera.start()
            onDispose { camera.stop() }
        }
        return remember(camera) { IosPacketCamera(camera) }
    }
}

private class IosPacketCamera(private val camera: IosCamera) : PacketCamera {
    override var isFlashOn: Boolean = false
        set(value) {
            field = value
            camera.setFlash(value)
        }

    override fun takePhoto(onExposed: (ImageBitmap?) -> Unit, onPhoto: (PacketPhoto?) -> Unit) {
        camera.takePhoto(
            onExposed = { frame -> onExposed(frame?.let { PacketPhoto(it).thumbnail(FRAME_PIXELS) }) },
            onPhoto = { picture -> onPhoto(picture?.let(::PacketPhoto)) },
        )
    }

    @Composable
    override fun Preview(modifier: Modifier) {
        SystemBarIcons(areStatusIconsWhite = true)
        UIKitView(
            factory = { camera.view },
            modifier = modifier,
            properties = UIKitInteropProperties(isInteractive = false, isNativeAccessibilityEnabled = false),
        )
    }
}
