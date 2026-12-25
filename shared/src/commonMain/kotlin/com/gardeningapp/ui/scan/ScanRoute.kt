package com.gardeningapp.ui.scan

import android.Manifest
import android.graphics.Bitmap
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.ui.components.BackHandler
import com.gardeningapp.ui.theme.GardenTheme

/**
 * The full-screen camera that photographs a packet's two sides, asking for the camera the first time.
 * [onTypeIn] leaves scanning for the empty form. Closing keeps an earlier result. The default view model is the
 * one the Seeds screen reads the result from.
 */
@Composable
fun ScanRoute(
    onTypeIn: () -> Unit,
    modifier: Modifier = Modifier,
    toast: String? = null,
    viewModel: ScanViewModel = viewModel(factory = ScanViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var isAnswered by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        isAnswered = true
        viewModel.updatePermission(it)
    }
    var isAsked by rememberSaveable { mutableStateOf(false) }
    val step = state.step
    LaunchedEffect(step) {
        if (step == ScanStep.NeedsPermission && !isAsked) {
            isAsked = true
            permission.launch(Manifest.permission.CAMERA)
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.updatePermission(context.isCameraAllowed())
        onPauseOrDispose { }
    }
    // Opening over a form, such as Save and scan another, would otherwise leave its keyboard up.
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    LaunchedEffect(Unit) {
        focus.clearFocus()
        keyboard?.hide()
    }
    BackHandler(onBack = viewModel::close)
    if (step == ScanStep.NeedsPermission && !isAnswered) {
        // Nothing behind the system's question: the explanation is for after a "no".
        Surface(modifier = modifier.fillMaxSize(), color = GardenTheme.colors.cameraBackground) {}
    } else if (step == ScanStep.NeedsPermission) {
        ScanPermissionScreen(
            onOpenSettings = { context.openAppSettings() },
            onTypeIn = onTypeIn,
            onClose = viewModel::close,
            modifier = modifier,
        )
    } else {
        Camera(
            state = state,
            toast = toast,
            onCapture = viewModel::capture,
            onRetake = { viewModel.retake(it, isCameraAllowed = true) },
            onRetry = { viewModel.scanAgain(isCameraAllowed = true) },
            onTypeIn = onTypeIn,
            onClose = viewModel::close,
            modifier = modifier,
        )
    }
}

/** The camera itself, which only exists once it is allowed. */
@Composable
private fun Camera(
    state: ScanUiState,
    onCapture: (Bitmap) -> Unit,
    onRetake: (PacketSide) -> Unit,
    onRetry: () -> Unit,
    onTypeIn: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    toast: String? = null,
) {
    val context = LocalContext.current
    val camera = rememberPacketCamera()
    val previewView = rememberPreviewView(camera)
    val haptics = LocalHapticFeedback.current
    var isShooting by remember { mutableStateOf(false) }
    var isHoldingStill by remember { mutableStateOf(false) }
    var exposures by remember { mutableIntStateOf(0) }
    // The frame on screen as the picture was taken, shown as its thumbnail until the photo itself arrives.
    var frame by remember { mutableStateOf<Pair<PacketSide, ImageBitmap>?>(null) }
    var isFlashOn by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isFlashOn) {
        camera.imageCaptureFlashMode = if (isFlashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
    }
    LightSystemBarIcons()
    ScanScreen(
        step = state.step,
        thumbnails = frame?.let { (side, bitmap) -> state.thumbnails.with(side, bitmap) } ?: state.thumbnails,
        isShutterEnabled = !isShooting,
        isFlashOn = isFlashOn,
        onShutter = {
            val side = (state.step as? ScanStep.Capturing)?.side ?: return@ScanScreen
            isShooting = true
            isHoldingStill = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            camera.takePacketPhoto(
                context = context,
                onExposed = {
                    isHoldingStill = false
                    exposures++
                    frame = previewView.bitmap?.let { side to it.asImageBitmap() }
                },
                onPhoto = { photo ->
                    isShooting = false
                    isHoldingStill = false
                    frame = null
                    photo?.let(onCapture)
                },
            )
        },
        onFlashToggle = { isFlashOn = !isFlashOn },
        // A retake while a photo is on its way would file that photo under the wrong side.
        onRetake = { if (!isShooting) onRetake(it) },
        onRetry = onRetry,
        onTypeIn = onTypeIn,
        onClose = onClose,
        preview = { CameraPreview(previewView, it) },
        isHoldingStill = isHoldingStill,
        exposures = exposures,
        toast = toast,
        modifier = modifier,
    )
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
