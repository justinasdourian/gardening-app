package com.gardeningapp.ui.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.scan.PacketReader

/** [Scanning] with the phone's [camera] and its [reader]. */
class PacketScanning(private val reader: PacketReader, private val camera: PhoneCamera) : Scanning {
    @Composable
    override fun rememberScanner(): Scanner {
        val crops = LocalAppContainer.current.repository.crops
        val viewModel = viewModel { ScanViewModel(reader, crops, ::currentDate) }
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val permission = camera.rememberPermission(viewModel::updatePermission)
        return CameraScanner(viewModel, state, camera, permission)
    }
}

private class CameraScanner(
    private val viewModel: ScanViewModel,
    private val state: ScanUiState,
    private val camera: PhoneCamera,
    private val permission: CameraPermission,
) : Scanner {
    override val canScan: Boolean get() = camera.exists

    override val isOpen: Boolean get() = state.step != ScanStep.Closed

    override val result: ScanResult? get() = state.result

    override fun start() = viewModel.start(permission.isAllowed)

    override fun retake(side: PacketSide) = viewModel.retake(side, permission.isAllowed)

    override fun scanAgain() = viewModel.scanAgain(permission.isAllowed)

    override fun discard() = viewModel.discard()

    @Composable
    override fun Camera(toast: String?, onTypeIn: () -> Unit, modifier: Modifier) {
        ScanRoute(camera = camera, viewModel = viewModel, onTypeIn = onTypeIn, modifier = modifier, toast = toast)
    }
}
