package com.gardeningapp.ui.scan

import android.Manifest
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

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
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        viewModel::updatePermission,
    )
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
    BackHandler(onBack = viewModel::close)
    if (step == ScanStep.NeedsPermission) {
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
    var isShooting by remember { mutableStateOf(false) }
    var isFlashOn by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isFlashOn) {
        camera.imageCaptureFlashMode = if (isFlashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
    }
    LightSystemBarIcons()
    ScanScreen(
        step = state.step,
        thumbnails = state.thumbnails,
        isShutterEnabled = !isShooting,
        isFlashOn = isFlashOn,
        onShutter = {
            isShooting = true
            camera.takePacketPhoto(context) { photo ->
                isShooting = false
                photo?.let(onCapture)
            }
        },
        onFlashToggle = { isFlashOn = !isFlashOn },
        onRetake = onRetake,
        onRetry = onRetry,
        onTypeIn = onTypeIn,
        onClose = onClose,
        preview = { CameraPreview(camera, it) },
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
