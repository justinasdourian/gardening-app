@file:OptIn(ExperimentalForeignApi::class)

package com.gardeningapp.ui.scan

import com.gardeningapp.data.scan.redrawn
import kotlin.math.roundToInt
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureDeviceRotationCoordinator
import platform.AVFoundation.AVCaptureDeviceTypeBuiltInDualWideCamera
import platform.AVFoundation.AVCaptureDeviceTypeBuiltInTripleCamera
import platform.AVFoundation.AVCaptureFlashModeOff
import platform.AVFoundation.AVCaptureFlashModeOn
import platform.AVFoundation.AVCapturePhoto
import platform.AVFoundation.AVCapturePhotoCaptureDelegateProtocol
import platform.AVFoundation.AVCapturePhotoOutput
import platform.AVFoundation.AVCapturePhotoQualityPrioritizationQuality
import platform.AVFoundation.AVCapturePhotoSettings
import platform.AVFoundation.AVCaptureResolvedPhotoSettings
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureSessionPresetPhoto
import platform.AVFoundation.AVCaptureSessionRuntimeErrorNotification
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.deviceType
import platform.AVFoundation.fileDataRepresentation
import platform.AVFoundation.hasFlash
import platform.AVFoundation.videoZoomFactor
import platform.AVFoundation.virtualDeviceSwitchOverVideoZoomFactors
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSError
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.UIKit.UIImage
import platform.UIKit.UIImageOrientation
import platform.UIKit.UIView
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_queue_create

/** The camera's picture, kept the size of its view and the way up the iPhone is held. */
private class PreviewHost(session: AVCaptureSession) : UIView(frame = CGRectZero.readValue()) {
    val video = AVCaptureVideoPreviewLayer(session = session)
    var angle: () -> Double = { 0.0 }

    init {
        video.videoGravity = AVLayerVideoGravityResizeAspectFill
        layer.addSublayer(video)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        video.frame = bounds
        val connection = video.connection ?: return
        val degrees = angle()
        if (connection.isVideoRotationAngleSupported(degrees)) connection.videoRotationAngle = degrees
    }
}

/** [device] as an [IosCamera]. The session is started and stopped off the main thread, which it would stall. */
internal class AvCamera(private val device: AVCaptureDevice) : IosCamera {
    private val session = AVCaptureSession()
    private val output = AVCapturePhotoOutput()
    private val queue = dispatch_queue_create("camera", null)
    private val host = PreviewHost(session)
    private val rotation = AVCaptureDeviceRotationCoordinator(device, host.video)
    private var errorObserver: Any? = null
    private var isFlashOn = false
    private var isConfigured = false

    // The output only holds its delegate weakly.
    private var delegate: PhotoDelegate? = null

    override val view: UIView get() = host

    init {
        host.angle = { rotation.videoRotationAngleForHorizonLevelPreview }
    }

    override fun start() {
        errorObserver = NSNotificationCenter.defaultCenter.addObserverForName(
            AVCaptureSessionRuntimeErrorNotification,
            session,
            null,
        ) { _ -> dispatch_async(queue) { session.startRunning() } }
        dispatch_async(queue) {
            if (!isConfigured) configure()
            // It starts again by itself after a phone call.
            session.startRunning()
            dispatch_async(dispatch_get_main_queue()) { host.setNeedsLayout() }
        }
    }

    override fun stop() {
        errorObserver?.let(NSNotificationCenter.defaultCenter::removeObserver)
        errorObserver = null
        dispatch_async(queue) { session.stopRunning() }
    }

    override fun setFlash(isOn: Boolean) {
        isFlashOn = isOn
    }

    override fun takePhoto(onExposed: (UIImage?) -> Unit, onPhoto: (UIImage?) -> Unit) {
        val angle = rotation.videoRotationAngleForHorizonLevelCapture
        dispatch_async(queue) {
            val connection = output.connectionWithMediaType(AVMediaTypeVideo)
            if (connection == null || !session.isRunning()) {
                dispatch_async(dispatch_get_main_queue()) { onPhoto(null) }
                return@dispatch_async
            }
            if (connection.isVideoRotationAngleSupported(angle)) connection.videoRotationAngle = angle
            val settings = AVCapturePhotoSettings.photoSettings()
            settings.photoQualityPrioritization = AVCapturePhotoQualityPrioritizationQuality
            if (device.hasFlash) settings.flashMode = if (isFlashOn) AVCaptureFlashModeOn else AVCaptureFlashModeOff
            val next = PhotoDelegate(onExposed, onPhoto)
            delegate = next
            output.capturePhotoWithSettings(settings, next)
        }
    }

    private fun configure() {
        session.beginConfiguration()
        session.sessionPreset = AVCaptureSessionPresetPhoto
        val input = AVCaptureDeviceInput.deviceInputWithDevice(device, null)
        if (input != null && session.canAddInput(input)) session.addInput(input)
        if (session.canAddOutput(output)) session.addOutput(output)
        output.maxPhotoQualityPrioritization = AVCapturePhotoQualityPrioritizationQuality
        session.commitConfiguration()
        zoomToWideLens()
        isConfigured = true
    }

    /** These two start on the ultra wide lens, which would make the packet small. */
    private fun zoomToWideLens() {
        val startsUltraWide = device.deviceType == AVCaptureDeviceTypeBuiltInTripleCamera ||
            device.deviceType == AVCaptureDeviceTypeBuiltInDualWideCamera
        val wide = device.virtualDeviceSwitchOverVideoZoomFactors.firstOrNull() as? NSNumber
        if (!startsUltraWide || wide == null || !device.lockForConfiguration(null)) return
        device.videoZoomFactor = wide.doubleValue
        device.unlockForConfiguration()
    }
}

private class PhotoDelegate(private val onExposed: (UIImage?) -> Unit, private val onPhoto: (UIImage?) -> Unit) :
    NSObject(),
    AVCapturePhotoCaptureDelegateProtocol {
    override fun captureOutput(
        output: AVCapturePhotoOutput,
        willCapturePhotoForResolvedSettings: AVCaptureResolvedPhotoSettings,
    ) {
        dispatch_async(dispatch_get_main_queue()) { onExposed(null) }
    }

    override fun captureOutput(
        output: AVCapturePhotoOutput,
        didFinishProcessingPhoto: AVCapturePhoto,
        error: NSError?,
    ) {
        val data = didFinishProcessingPhoto.fileDataRepresentation()
        val picture = if (error == null && data != null) UIImage.imageWithData(data)?.upright() else null
        dispatch_async(dispatch_get_main_queue()) { onPhoto(picture) }
    }

    private fun UIImage.upright(): UIImage {
        if (imageOrientation == UIImageOrientation.UIImageOrientationUp) return this
        val (width, height) = size.useContents { (width * scale).roundToInt() to (height * scale).roundToInt() }
        return redrawn(width, height)
    }
}
