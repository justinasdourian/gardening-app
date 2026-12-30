package com.gardeningapp.ui.gardens

import com.gardeningapp.data.CropNames
import com.gardeningapp.data.GardenList
import com.gardeningapp.ui.components.ZoneFormState

/** The sheet over the screen she opened her gardens from. */
sealed interface GardenSheet {
    data object None : GardenSheet

    data object List : GardenSheet

    /** Naming a new garden, which starts with the ZIP code and zone of the open one. */
    data class Add(val name: String, val zipCode: String?, val zone: String?) : GardenSheet

    data class Edit(val gardenId: Long, val name: String) : GardenSheet
}

/** What removing the garden being edited would do, for its confirmation. */
data class GardenRemoval(
    val gardenId: Long,
    val name: String,
    val bedCount: Int,
    val growingCount: Int,
    val plannedCount: Int,
    val hasHistory: Boolean,
    /** Delete its history too is ticked. */
    val deletesHistory: Boolean = false,
) {
    /** Only worth asking when History would otherwise keep something. */
    val offersDeleteHistory: Boolean get() = growingCount > 0 || hasHistory
}

sealed interface GardenDialog {
    data object None : GardenDialog

    /** She has as many gardens as she can add. */
    data object Full : GardenDialog

    data class Remove(val removal: GardenRemoval) : GardenDialog
}

data class GardensUiState(
    val gardens: kotlin.collections.List<GardenSummary> = emptyList(),
    /** The garden on the map. */
    val openId: Long? = null,
    val sheet: GardenSheet = GardenSheet.None,
    val dialog: GardenDialog = GardenDialog.None,
    /** The ZIP code sheet over the Add or Edit sheet, or null while closed. */
    val zoneForm: ZoneFormState? = null,
    /** Set when she picked, added or removed a garden, until the map is shown. */
    val isShowingMap: Boolean = false,
) {
    private val typed: String?
        get() = when (sheet) {
            is GardenSheet.Add -> sheet.name
            is GardenSheet.Edit -> sheet.name
            GardenSheet.None, GardenSheet.List -> null
        }

    /** The other garden that already has the typed name, or null. */
    val takenName: String?
        get() {
            val key = CropNames.key(typed ?: return null)
            val editing = (sheet as? GardenSheet.Edit)?.gardenId
            return gardens.map { it.garden }.firstOrNull { it.id != editing && CropNames.key(it.name) == key }?.name
        }

    val canSave: Boolean get() = typed?.let { CropNames.clean(it).isNotEmpty() } == true && takenName == null

    val isMany: Boolean get() = gardens.size > 1

    val isFull: Boolean get() = gardens.size >= GardenList.MAX_GARDENS
}
