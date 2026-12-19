package com.gardeningapp.ui.planting

import androidx.annotation.StringRes
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.CropNames
import com.gardeningapp.data.CropSuggestion
import com.gardeningapp.data.SeedPacket
import java.time.LocalDate

/** The plant and edit form. */
data class PlantingForm(
    val bedId: Long,
    val area: BedArea,
    /** Null when adding a planting to open ground, else the planting being edited. */
    val editingPlantingId: Long?,
    val plantedDate: LocalDate,
    val cropName: String = "",
    val variety: String = "",
    val plantCount: Int = 1,
    val cropSuggestions: List<CropSuggestion> = emptyList(),
    val varietySuggestions: List<String> = emptyList(),
    /** The crop's packets that can be planted from, plus the one this planting is already linked to. */
    val packets: List<SeedPacket> = emptyList(),
    /** The packet being planted from, or null for none. */
    val seedPacketId: Long? = null,
    val isSaving: Boolean = false,
    @StringRes val errorRes: Int? = null,
) {
    val isEditing: Boolean get() = editingPlantingId != null
    val canSave: Boolean get() = cropName.isNotBlank() && !isSaving

    /** Picks [packetId] and takes its variety, or unpicks it when it was the pick. Unknown ids do nothing. */
    fun withPacketPicked(packetId: Long): PlantingForm {
        if (packetId == seedPacketId) return copy(seedPacketId = null)
        val packet = packets.firstOrNull { it.id == packetId } ?: return this
        return copy(seedPacketId = packetId, variety = packet.variety.orEmpty())
    }

    /** Drops the pick once the crop or variety no longer matches its packet. Call after the user edits either. */
    fun withPickChecked(): PlantingForm {
        val picked = packets.firstOrNull { it.id == seedPacketId } ?: return copy(seedPacketId = null)
        val matches = CropNames.key(cropName) == CropNames.key(picked.cropName) &&
            CropNames.key(variety) == CropNames.key(picked.variety.orEmpty())
        return if (matches) this else copy(seedPacketId = null)
    }
}
