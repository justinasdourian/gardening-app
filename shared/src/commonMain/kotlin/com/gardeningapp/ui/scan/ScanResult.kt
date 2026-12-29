package com.gardeningapp.ui.scan

import com.gardeningapp.data.scan.ScannedPacket

/** A finished scan. [id] tells one scan from the next, so the form fills once from each. */
data class ScanResult(val id: Int, val scanned: ScannedPacket, val thumbnails: ScanThumbnails)
