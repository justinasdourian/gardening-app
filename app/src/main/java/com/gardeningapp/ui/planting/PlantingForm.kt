package com.gardeningapp.ui.planting

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.CropNames
import com.gardeningapp.data.CropSuggestion
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.data.Sowing
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

/** The plant and edit form. */
data class PlantingForm(
    val bedId: Long,
    /** The bed's name, for the line under the title. */
    val bedName: String,
    val area: BedArea,
    /** Null when adding a planting to open ground, else the planting being edited. */
    val editingPlantingId: Long?,
    val plantedDate: LocalDate,
    /** The latest planted date allowed: the first harvest she logged, or null for any day. */
    val latestDate: LocalDate? = null,
    val cropName: String = "",
    val variety: String = "",
    /** Null until picked, and Save stays off until it is. A new crop starts with neither; a known one with its last. */
    val sowing: Sowing? = null,
    /** True once the gardener has picked one, so a later crop change no longer replaces it. */
    val isSowingTouched: Boolean = false,
    val plantCount: Int = 1,
    /** The gardener's notes on this planting, at most [com.gardeningapp.data.GardenRepository.MAX_NOTES_LENGTH] characters. */
    val notes: String = "",
    val cropSuggestions: List<CropSuggestion> = emptyList(),
    val varietySuggestions: List<String> = emptyList(),
    /** The crop's packets that can be planted from, plus the one this planting is already linked to. */
    val packets: List<SeedPacket> = emptyList(),
    /** The packet being planted from, or null for none. */
    val seedPacketId: Long? = null,
    /** [area] as drawn on the map, which differs when the bed is turned. It is what the form reads out. */
    val drawnArea: BedArea = area,
    val isSaving: Boolean = false,
    val errorRes: StringResource? = null,
) {
    val isEditing: Boolean get() = editingPlantingId != null
    val canSave: Boolean get() = cropName.isNotBlank() && sowing != null && !isSaving

    /** Plants are counted only for plantings that were planted, not sown. */
    val hasPlantCount: Boolean get() = sowing == Sowing.Planted

    /** The packet being planted from, if it is among [packets]. */
    val pickedPacket: SeedPacket? get() = packets.firstOrNull { it.id == seedPacketId }

    /** Sets how it went in, and keeps it from being replaced by the crop's remembered one. */
    fun withSowing(sowing: Sowing): PlantingForm = copy(sowing = sowing, isSowingTouched = true)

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
