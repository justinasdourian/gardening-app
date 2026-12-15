package com.gardeningapp.ui.scan

import android.graphics.Bitmap
import com.gardeningapp.data.scan.ScannedPacket

/** The two sides of a packet, in the order the camera asks for them. */
enum class PacketSide { Front, Back }

/** Small copies of the two photos, for retaking a side. */
data class ScanThumbnails(val front: Bitmap? = null, val back: Bitmap? = null) {
    fun with(side: PacketSide, photo: Bitmap?): ScanThumbnails = when (side) {
        PacketSide.Front -> copy(front = photo)
        PacketSide.Back -> copy(back = photo)
    }
}

/** A finished scan. [id] is different for every read, so a form fills from each one only once. */
data class ScanResult(val id: Int, val scanned: ScannedPacket, val thumbnails: ScanThumbnails)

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
