package com.gardeningapp.ui.seeds

import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket

/** Realistic packets for previews. */
internal object SeedsPreviewData {
    const val YEAR = 2026

    val packets = listOf(
        packet(1, 1, "Tomato", "Sungold", 2025, SeedAmount.Some, count = 30, source = "Baker Creek"),
        packet(2, 1, "Tomato", "Cherokee Purple", 2024, SeedAmount.Full, count = 25, source = "Saved seed"),
        packet(3, 1, "Tomato", null, null, SeedAmount.Low, count = null, source = null),
        packet(4, 2, "Lettuce", "Little Gem", 2026, SeedAmount.Empty, count = 500, source = null),
    )

    val state = SeedsUiState(
        isLoaded = true,
        hasPackets = true,
        list = seedList(packets, query = ""),
        currentYear = YEAR,
    )

    private fun packet(
        id: Long,
        cropId: Long,
        crop: String,
        variety: String?,
        year: Int?,
        amount: SeedAmount,
        count: Int?,
        source: String?,
    ) = SeedPacket(id, cropId, crop, variety, year, amount, count, source, notes = null)
}
