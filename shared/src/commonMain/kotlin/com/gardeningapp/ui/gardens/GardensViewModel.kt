package com.gardeningapp.ui.gardens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.AppContainer
import com.gardeningapp.data.CropNames
import com.gardeningapp.data.GardenList
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.codePointLength
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.timing.ZoneSettings
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.garden_removed
import com.gardeningapp.shared.resources.reminder_message_save_failed
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.ZoneEditor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** Her gardens: the list, adding, renaming, switching and removing. [notices] is where the map says what it did. */
class GardensViewModel(
    private val repository: GardenRepository,
    zones: ZoneSettings,
    private val notices: MutableStateFlow<Message?>,
    private val currentDate: () -> LocalDate,
) : ViewModel() {
    private val gardens: GardenList = repository.gardens

    /** The ZIP code sheet over the Add or Edit sheet. */
    val zoneEditor = ZoneEditor(zones, viewModelScope)

    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<GardensUiState> = combine(
        repository.observeGardenSummaries(),
        gardens.openGarden,
        local,
        zoneEditor.form,
    ) { summaries, open, local, zoneForm ->
        GardensUiState(summaries, open?.id, local.sheet, local.dialog, zoneForm, local.isShowingMap)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, GardensUiState())

    fun openList() = local.update { it.copy(sheet = GardenSheet.List) }

    /** Closes its sheets for a notification's planting, keeping a garden she is still typing. */
    fun closeUnlessTyping() {
        val sheet = local.value.sheet
        if (sheet !is GardenSheet.Add && sheet !is GardenSheet.Edit) close()
    }

    fun close() {
        zoneEditor.close()
        local.update { it.copy(sheet = GardenSheet.None, dialog = GardenDialog.None) }
    }

    fun switchTo(gardenId: Long) = attempt {
        gardens.show(gardenId)
        showMap()
    }

    fun openAdd() {
        if (uiState.value.isFull) {
            local.update { it.copy(dialog = GardenDialog.Full) }
            return
        }
        viewModelScope.launch {
            val (zipCode, zone) = gardens.openZone()
            local.update { it.copy(sheet = GardenSheet.Add("", zipCode, zone)) }
        }
    }

    fun openEdit(gardenId: Long) {
        val garden = uiState.value.gardens.firstOrNull { it.garden.id == gardenId }?.garden ?: return
        local.update { it.copy(sheet = GardenSheet.Edit(gardenId, garden.name)) }
    }

    /** Names are cut off at the limit rather than refused. */
    fun setName(typed: String) {
        var name = typed
        while (name.codePointLength() > GardenList.MAX_NAME_LENGTH) name = name.dropLast(1)
        local.update {
            val sheet = when (val sheet = it.sheet) {
                is GardenSheet.Add -> sheet.copy(name = name)
                is GardenSheet.Edit -> sheet.copy(name = name)
                GardenSheet.None, GardenSheet.List -> sheet
            }
            it.copy(sheet = sheet)
        }
    }

    /** Adds the new garden and shows it, or saves the new name. Editing from Settings goes back to the list. */
    fun save(isFromSettings: Boolean) {
        val state = uiState.value
        val sheet = local.value.sheet
        // A second quick tap finds the sheet already gone, though the state shown may not have caught up.
        if (!state.canSave || sheet == GardenSheet.None) return
        local.update { it.copy(sheet = GardenSheet.None) }
        attempt {
            when (sheet) {
                is GardenSheet.Add -> {
                    val id = gardens.add(sheet.name, sheet.zipCode to sheet.zone)
                    gardens.show(id)
                    showMap()
                }

                is GardenSheet.Edit -> {
                    gardens.rename(sheet.gardenId, CropNames.clean(sheet.name))
                    if (isFromSettings) openList()
                }

                GardenSheet.None, GardenSheet.List -> Unit
            }
        }
    }

    /** The ZIP code sheet for the garden being added or edited. */
    fun editZone() {
        when (val sheet = local.value.sheet) {
            is GardenSheet.Add -> zoneEditor.open(sheet.zipCode, sheet.zone) { zipCode, zone ->
                local.update {
                    val current = it.sheet as? GardenSheet.Add ?: return@update it
                    it.copy(sheet = current.copy(zipCode = zipCode ?: current.zipCode, zone = zone))
                }
            }

            is GardenSheet.Edit -> {
                val garden = uiState.value.gardens.firstOrNull { it.garden.id == sheet.gardenId }?.garden ?: return
                zoneEditor.open(garden.zipCode, garden.zone) { zipCode, zone ->
                    gardens.setGardenZone(sheet.gardenId, zone, zipCode)
                }
            }

            GardenSheet.None, GardenSheet.List -> Unit
        }
    }

    fun askRemove() {
        val state = uiState.value
        val sheet = state.sheet as? GardenSheet.Edit ?: return
        val summary = state.gardens.firstOrNull { it.garden.id == sheet.gardenId } ?: return
        if (!state.isMany) return
        val removal = GardenRemoval(
            gardenId = sheet.gardenId,
            name = summary.garden.name,
            bedCount = summary.beds.size,
            growingCount = summary.plantedCount,
            plannedCount = summary.plannedCount,
            hasHistory = summary.hasHistory,
        )
        local.update { it.copy(dialog = GardenDialog.Remove(removal)) }
    }

    fun setDeletesHistory(deletes: Boolean) = local.update {
        val dialog = it.dialog as? GardenDialog.Remove ?: return@update it
        it.copy(dialog = GardenDialog.Remove(dialog.removal.copy(deletesHistory = deletes)))
    }

    fun dismissDialog() = local.update { it.copy(dialog = GardenDialog.None) }

    fun confirmRemove() {
        val removal = (local.value.dialog as? GardenDialog.Remove)?.removal ?: return
        local.update { it.copy(dialog = GardenDialog.None, sheet = GardenSheet.None) }
        attempt {
            gardens.remove(removal.gardenId, currentDate(), removal.deletesHistory)
            notices.value = Message(Res.string.garden_removed, listOf(removal.name))
            showMap()
        }
    }

    fun mapShown() = local.update { it.copy(isShowingMap = false) }

    private fun showMap() = local.update { it.copy(sheet = GardenSheet.None, isShowingMap = true) }

    /** Runs a write, and says so when it can't be saved, such as after a change made elsewhere. */
    private fun attempt(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: IllegalArgumentException) {
                notices.value = Message(Res.string.reminder_message_save_failed)
            } catch (e: IllegalStateException) {
                notices.value = Message(Res.string.reminder_message_save_failed)
            }
        }
    }

    private data class Local(
        val sheet: GardenSheet = GardenSheet.None,
        val dialog: GardenDialog = GardenDialog.None,
        val isShowingMap: Boolean = false,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GardensViewModel(container.repository, container.timing.zones, container.gardenNotices, ::currentDate)
            }
        }
    }
}
