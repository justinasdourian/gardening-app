package com.gardeningapp.ui.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors

/**
 * A still camera set for reading small print: the sensor's largest normal photo, with focus and exposure locked
 * before each shot.
 */
@Composable
fun rememberPacketCamera(): LifecycleCameraController {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val camera = remember { packetCamera(context) }
    DisposableEffect(camera, owner) {
        camera.bindToLifecycle(owner)
        onDispose { camera.unbind() }
    }
    return camera
}

/** The view that shows what [camera] sees. Its bitmap is the frame on screen at that moment. */
@Composable
fun rememberPreviewView(camera: LifecycleCameraController): PreviewView {
    val context = LocalContext.current
    return remember(camera) { PreviewView(context).apply { controller = camera } }
}

/** The live view held by [view]. */
@Composable
fun CameraPreview(view: PreviewView, modifier: Modifier = Modifier) {
    AndroidView(factory = { view }, modifier = modifier)
}

/**
 * Takes a photo and hands [onPhoto] the upright picture, or null if the camera couldn't take it. [onExposed] is
 * called first, once the sensor has started on the picture, which comes well before [onPhoto].
 */
fun LifecycleCameraController.takePacketPhoto(context: Context, onExposed: () -> Unit, onPhoto: (Bitmap?) -> Unit) {
    val worker = Executors.newSingleThreadExecutor()
    val main = ContextCompat.getMainExecutor(context)
    takePicture(
        worker,
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureStarted() {
                main.execute(onExposed)
            }

            override fun onCaptureSuccess(image: ImageProxy) {
                val photo = image.use { it.upright() }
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

private fun packetCamera(context: Context): LifecycleCameraController = LifecycleCameraController(context).apply {
    setEnabledUseCases(CameraController.IMAGE_CAPTURE)
    imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
    imageCaptureResolutionSelector = ResolutionSelector.Builder()
        .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
        .build()
}

private fun ImageProxy.upright(): Bitmap {
    val bitmap = toBitmap()
    val degrees = imageInfo.rotationDegrees
    if (degrees == 0) return bitmap
    val turn = Matrix().apply { postRotate(degrees.toFloat()) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, turn, true)
}
