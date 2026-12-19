package com.gardeningapp.ui.seeds

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.CropDetails
import com.gardeningapp.data.CropVariety
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.PacketDetails
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.data.Sowing
import java.time.LocalDate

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
    )

    /** Tomato with two varieties that have packets and one that is only planted. */
    val cropDetails = CropDetails(
        id = 1,
        name = "Tomato",
        packets = 3,
        plantings = 5,
        varieties = listOf(
            CropVariety("Cherokee Purple", packets = 1, plantings = 1, newestPacketId = 2, newestPlantingId = 4),
            CropVariety("Roma", packets = 0, plantings = 2, newestPacketId = null, newestPlantingId = 5),
            CropVariety("Sungold", packets = 1, plantings = 2, newestPacketId = 1, newestPlantingId = 2),
        ),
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

    /** A packet that was planted from, with one planting still growing and one cleared. */
    val details = PacketDetails(
        packet = packets.first().copy(notes = "Best producer last year. Start indoors mid-March."),
        plantedFrom = listOf(
            HistoryEntry(planting(1, LocalDate.of(2026, 10, 20), removed = null), "Bed C"),
            HistoryEntry(planting(2, LocalDate.of(2026, 4, 28), removed = LocalDate.of(2026, 10, 2)), "Bed A"),
        ),
    )

    private fun planting(id: Long, planted: LocalDate, removed: LocalDate?) = Planting(
        id = id,
        bedId = 1,
        area = BedArea.foot(0, 0),
        cropId = 1,
        cropName = "Tomato",
        variety = "Sungold",
        sowing = Sowing.Planted,
        plantCount = 1,
        plantedDate = planted,
        removedDate = removed,
        notes = null,
        isCanceled = false,
        seedPacketId = 1,
    )
}
