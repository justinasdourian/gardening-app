package com.gardeningapp.ui.scan

/** What the camera overlay shows. */
sealed interface ScanStep {
    data object Closed : ScanStep

    /** The gardener hasn't allowed the camera. */
    data object NeedsPermission : ScanStep

    /** Waiting for a photo of [side]. */
    data class Capturing(val side: PacketSide) : ScanStep

    data object Reading : ScanStep

    /** Nothing on either side could be read. */
    data object NothingRead : ScanStep
}

/** [result] stays while the form it filled is open, even with the camera open again over it. */
data class ScanUiState(
    val step: ScanStep = ScanStep.Closed,
    val thumbnails: ScanThumbnails = ScanThumbnails(),
    val result: ScanResult? = null,
)
