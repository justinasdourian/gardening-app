package com.gardeningapp.ui.seeds

import com.gardeningapp.data.CropNames
import com.gardeningapp.data.SeedPacket

/** One crop's packets, under its heading. */
data class SeedCrop(val cropId: Long, val name: String, val packets: List<SeedPacket>)

/** The Seeds list: [crops] to show, and how many used-up packets [hiddenUsedUp] it left out. */
data class SeedList(val crops: List<SeedCrop>, val hiddenUsedUp: Int)

/**
 * [packets] as the Seeds tab lists them, grouped by crop A to Z, then variety A to Z (no variety last), then
 * newest year first. Used-up packets are hidden and counted, unless [query] is set: then every packet whose crop
 * or variety contains it shows, ignoring case and extra spaces.
 */
fun seedList(packets: List<SeedPacket>, query: String): SeedList {
    val key = CropNames.key(query)
    val isSearching = key.isNotEmpty()
    val shown = if (isSearching) packets.filter { it.matches(key) } else packets.filterNot { it.isUsedUp }
    val crops = shown.groupBy { it.cropId }.values
        .map { group -> SeedCrop(group.first().cropId, group.first().cropName, group.sortedWith(packetOrder)) }
        .sortedBy { CropNames.key(it.name) }
    return SeedList(crops, hiddenUsedUp = if (isSearching) 0 else packets.count { it.isUsedUp })
}

private val packetOrder = compareBy<SeedPacket>(
    { it.variety == null },
    { it.variety?.let(CropNames::key) },
).thenByDescending { it.year }.thenByDescending { it.id }

private fun SeedPacket.matches(key: String): Boolean =
    key in CropNames.key(cropName) || variety?.let { key in CropNames.key(it) } == true
