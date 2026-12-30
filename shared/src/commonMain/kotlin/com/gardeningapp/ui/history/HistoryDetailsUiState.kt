package com.gardeningapp.ui.history

import com.gardeningapp.data.CropDetails
import com.gardeningapp.data.CropNames
import com.gardeningapp.data.CropVariety
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.harvests.HarvestSheet
import kotlinx.datetime.LocalDate

data class HistoryDetailsUiState(
    /** The date a growing planting's days run to. */
    val today: LocalDate,
    /** False until the planting has been read. */
    val isLoaded: Boolean = false,
    /** Null once loaded only if the planting no longer exists. */
    val entry: HistoryEntry? = null,
    /** The packet the planting came from, or null if it has none. */
    val seedPacket: SeedPacket? = null,
    /** The planting's crop with its varieties, for renaming. */
    val crop: CropDetails? = null,
    /** Every crop's name, so renaming onto another crop's can be refused as you type. */
    val cropNames: List<String> = emptyList(),
    /** A cleared planting whose ground is still free. */
    val canUndoClear: Boolean = false,
    val message: Message? = null,
    /** What she logged for the planting, oldest first. */
    val harvests: List<Harvest> = emptyList(),
    val harvestSheet: HarvestSheet = HarvestSheet.None,
    /** The bed is named with its garden: she has two, or removed this one. */
    val isNamingGarden: Boolean = false,
) {
    /** The planting's variety as the crop lists it, with what else uses it. */
    val variety: CropVariety?
        get() = entry?.planting?.variety?.let { name ->
            crop?.varieties?.firstOrNull { CropNames.key(it.name) == CropNames.key(name) }
        }

    /** A crop with packets is renamed from its sheet on the Seeds tab, so only a seedless crop is renamed here. */
    val canRenameCrop: Boolean get() = crop?.packets == 0

    /** Likewise a variety is renamed by editing its packet, so only a seedless variety is renamed here. */
    val canRenameVariety: Boolean get() = variety?.packets == 0
}
