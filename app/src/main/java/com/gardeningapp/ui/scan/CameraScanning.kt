package com.gardeningapp.ui.scan

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Android's [Scanning]: CameraX takes the photos and ML Kit reads them. */
class CameraScanning : Scanning {
    @Composable
    override fun rememberScanner(): Scanner {
        val viewModel: ScanViewModel = viewModel(factory = ScanViewModel.Factory)
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val context = LocalContext.current
        val canScan = remember(context) { context.hasCamera() }
        return CameraScanner(viewModel, state, context, canScan)
    }
}

private class CameraScanner(
    private val viewModel: ScanViewModel,
    private val state: ScanUiState,
    private val context: Context,
    override val canScan: Boolean,
) : Scanner {
    override val isOpen: Boolean get() = state.step != ScanStep.Closed

    override val result: ScanResult? get() = state.result

    override fun start() = viewModel.start(context.isCameraAllowed())

    override fun retake(side: PacketSide) = viewModel.retake(side, context.isCameraAllowed())

    override fun scanAgain() = viewModel.scanAgain(context.isCameraAllowed())

    override fun discard() = viewModel.discard()

    @Composable
    override fun Camera(toast: String?, onTypeIn: () -> Unit, modifier: Modifier) {
        ScanRoute(onTypeIn = onTypeIn, modifier = modifier, toast = toast, viewModel = viewModel)
    }
}
