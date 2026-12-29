package com.gardeningapp.ui.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.LocalActivity
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gardeningapp.data.scan.PacketPhoto
import java.util.concurrent.Executors

/**
 * A still camera set for reading small print: the sensor's largest normal photo, with focus and exposure locked
 * before each shot. It runs while this is composed.
 */
@Composable
fun rememberAndroidPacketCamera(): PacketCamera {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val camera = remember { AndroidPacketCamera(context) }
    DisposableEffect(camera, owner) {
        camera.controller.bindToLifecycle(owner)
        onDispose { camera.controller.unbind() }
    }
    return camera
}

private class AndroidPacketCamera(private val context: Context) : PacketCamera {
    val controller = LifecycleCameraController(context).apply {
        setEnabledUseCases(CameraController.IMAGE_CAPTURE)
        imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
        imageCaptureResolutionSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
            .build()
    }

    /** The view that shows what the camera sees. Its bitmap is the frame on screen at that moment. */
    private val view = PreviewView(context).apply { controller = this@AndroidPacketCamera.controller }

    override var isFlashOn: Boolean = false
        set(value) {
            field = value
            controller.imageCaptureFlashMode = if (value) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
        }

    override fun takePhoto(onExposed: (ImageBitmap?) -> Unit, onPhoto: (PacketPhoto?) -> Unit) {
        val worker = Executors.newSingleThreadExecutor()
        val main = ContextCompat.getMainExecutor(context)
        controller.takePicture(
            worker,
            object : ImageCapture.OnImageCapturedCallback() {
                // Comes once the sensor has started on the picture, well before the picture itself.
                override fun onCaptureStarted() {
                    main.execute { onExposed(view.bitmap?.asImageBitmap()) }
                }

                override fun onCaptureSuccess(image: ImageProxy) {
                    val photo = PacketPhoto(image.use { it.upright() })
                    main.execute { onPhoto(photo) }
                    worker.shutdown()
                }

                override fun onError(exception: ImageCaptureException) {
                    main.execute { onPhoto(null) }
                    worker.shutdown()
                }
            },
        )
    }

    @Composable
    override fun Preview(modifier: Modifier) {
        LightSystemBarIcons()
        AndroidView(factory = { view }, modifier = modifier)
    }
}

private fun ImageProxy.upright(): Bitmap {
    val bitmap = toBitmap()
    val degrees = imageInfo.rotationDegrees
    if (degrees == 0) return bitmap
    val turn = Matrix().apply { postRotate(degrees.toFloat()) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, turn, true)
}

/** The camera is black, so the status and navigation bar icons turn light while it shows. */
@Composable
private fun LightSystemBarIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val wasStatusDark = bars.isAppearanceLightStatusBars
        val wasNavigationDark = bars.isAppearanceLightNavigationBars
        bars.isAppearanceLightStatusBars = false
        bars.isAppearanceLightNavigationBars = false
        onDispose {
            bars.isAppearanceLightStatusBars = wasStatusDark
            bars.isAppearanceLightNavigationBars = wasNavigationDark
        }
    }
}
