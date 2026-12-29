package com.gardeningapp.ui.scan

import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceDiscoverySession
import platform.AVFoundation.AVCaptureDevicePositionBack
import platform.AVFoundation.AVCaptureDeviceTypeBuiltInDualCamera
import platform.AVFoundation.AVCaptureDeviceTypeBuiltInDualWideCamera
import platform.AVFoundation.AVCaptureDeviceTypeBuiltInTripleCamera
import platform.AVFoundation.AVCaptureDeviceTypeBuiltInWideAngleCamera
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** The iPhone's own back camera. */
class AvCameraSource : IosCameraSource {
    /**
     * A camera that switches lenses by itself if there is one, since newer iPhones can't focus the wide lens on
     * something as close as a packet.
     */
    private val device: AVCaptureDevice? by lazy {
        AVCaptureDeviceDiscoverySession.discoverySessionWithDeviceTypes(
            listOf(
                AVCaptureDeviceTypeBuiltInTripleCamera,
                AVCaptureDeviceTypeBuiltInDualWideCamera,
                AVCaptureDeviceTypeBuiltInDualCamera,
                AVCaptureDeviceTypeBuiltInWideAngleCamera,
            ),
            AVMediaTypeVideo,
            AVCaptureDevicePositionBack,
        ).devices.filterIsInstance<AVCaptureDevice>().firstOrNull()
    }

    override val hasCamera: Boolean get() = device != null

    override val isAllowed: Boolean
        get() = AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo) == AVAuthorizationStatusAuthorized

    override fun ask(onAnswer: (Boolean) -> Unit) {
        AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { isGranted ->
            dispatch_async(dispatch_get_main_queue()) { onAnswer(isGranted) }
        }
    }

    override fun openCamera(): IosCamera = AvCamera(checkNotNull(device) { "This iPhone has no camera" })
}
