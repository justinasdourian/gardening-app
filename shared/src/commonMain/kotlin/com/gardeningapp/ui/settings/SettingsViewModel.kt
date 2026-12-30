package com.gardeningapp.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.AppContainer
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.GardenUndo
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.timing.ZoneSettings
import com.gardeningapp.notifications.NotificationStore
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_message_deleted
import com.gardeningapp.shared.resources.reminder_message_save_failed
import com.gardeningapp.shared.resources.reminder_message_type_off_none
import com.gardeningapp.shared.resources.reminder_message_type_on_none
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.MessageArg
import com.gardeningapp.ui.components.ZoneEditor
import com.gardeningapp.ui.components.ZoneFormState
import com.gardeningapp.ui.reminders.labelRes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** [isBlocked] reads whether the phone's settings stop notifications. */
class SettingsViewModel(
    private val reminders: ReminderRepository,
    private val store: NotificationStore,
    private val isBlocked: suspend () -> Boolean,
    private val currentDate: () -> LocalDate,
    private val animations: AnimationSettings,
    private val zones: ZoneSettings,
    private val gardenNames: Flow<List<String>> = flowOf(emptyList()),
) : ViewModel() {
    /** The Your zone sheet. */
    val zoneEditor = ZoneEditor(zones, viewModelScope)

    private val local = MutableStateFlow(SettingsUiState(today = currentDate()))

    /** Null until the phone has answered, which an iPhone takes a moment to do. */
    private val blocked = MutableStateFlow<Boolean?>(null)

    private val data = combine(
        store.isOn,
        reminders.settings.observeUsual(),
        reminders.settings.observeSaved(),
        reminders.observeReminders(),
    ) { isOn, usual, saved, all ->
        val kept = all.filter { it.isKept && !it.isFinished }
            .groupBy { it.type }
            .mapValues { (_, rows) -> rows.distinctBy { it.plantingId }.size }
        SettingsUiState(
            today = currentDate(),
            isLoaded = true,
            isNotifying = isOn,
            usual = usual,
            saved = saved,
            keptCounts = kept,
        )
    }

    private val timing = combine(zones.isOn, zones.zipCode, zones.zone, zoneEditor.form, ::Timing)

    private val switches = combine(animations.isHarvestBasketOn, timing, gardenNames, ::Triple)

    val uiState: StateFlow<SettingsUiState> = combine(data, local, blocked, switches) {
            data,
            local,
            isBlocked,
            (isHarvestBasketOn, timing, gardens),
        ->
        data.copy(
            isLoaded = isBlocked != null,
            isHarvestBasketOn = isHarvestBasketOn,
            isSuggestionsOn = timing.isOn,
            gardenNames = gardens,
            zipCode = timing.zipCode,
            zone = timing.zone,
            zoneForm = timing.form,
            page = local.page,
            isBlocked = isBlocked == true,
            sheet = local.sheet,
            dialog = local.dialog,
            message = local.message,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, local.value)

    init {
        refresh()
    }

    /** Re-reads the phone's settings, which she may have changed while away. */
    fun refresh() {
        viewModelScope.launch { blocked.value = isBlocked() }
    }

    fun show(page: SettingsPage) = local.update { it.copy(page = page) }

    /** Back to the first page with nothing open, for the next time Settings is opened. */
    fun leave() {
        zoneEditor.close()
        local.update {
            it.copy(page = SettingsPage.Main, sheet = null, dialog = SettingsDialog.None, message = null)
        }
    }

    fun setSuggestionsOn(isOn: Boolean) {
        viewModelScope.launch { zones.setOn(isOn) }
    }

    fun setNotifying(isOn: Boolean) {
        viewModelScope.launch { store.setOn(isOn) }
    }

    fun setHarvestBasketOn(isOn: Boolean) {
        viewModelScope.launch { animations.setHarvestBasketOn(isOn) }
    }

    fun setTypeOn(type: ReminderType, isOn: Boolean) = attempt {
        val undo = reminders.settings.setOn(type, isOn, currentDate())
        // Turning Plant off only stops its notifications, so there is nothing to say.
        if (type != ReminderType.Plant) say(typeMessage(type, isOn, undo))
    }

    fun edit(type: ReminderType) {
        val usual = uiState.value.usual[type] ?: return
        local.update { it.copy(sheet = TimingForm.of(usual)) }
    }

    fun editSaved(savedId: Long) {
        val saved = uiState.value.saved.firstOrNull { it.id == savedId } ?: return
        local.update { it.copy(sheet = TimingForm.of(saved)) }
    }

    fun change(change: (TimingForm) -> TimingForm) = local.update { it.copy(sheet = it.sheet?.let(change)) }

    fun closeSheet() = local.update { it.copy(sheet = null) }

    fun save() {
        val form = local.value.sheet?.takeIf { it.canSave } ?: return
        closeSheet()
        attempt {
            val savedId = form.savedId
            if (savedId == null) {
                reminders.settings.setTiming(form.type, form.days, form.savedEveryDays)
            } else {
                reminders.settings.updateSaved(savedId, form.title, form.days, form.savedEveryDays)
            }
        }
    }

    fun askReset() = local.update { it.copy(dialog = SettingsDialog.Reset) }

    fun askDeleteSaved() {
        val form = local.value.sheet ?: return
        val savedId = form.savedId ?: return
        val title = uiState.value.saved.firstOrNull { it.id == savedId }?.title ?: return
        local.update { it.copy(dialog = SettingsDialog.DeleteCustom(savedId, title)) }
    }

    fun dismissDialog() = local.update { it.copy(dialog = SettingsDialog.None) }

    fun confirmReset() {
        dismissDialog()
        attempt { reminders.settings.reset() }
    }

    fun confirmDeleteSaved() {
        val dialog = local.value.dialog as? SettingsDialog.DeleteCustom ?: return
        local.update { it.copy(dialog = SettingsDialog.None, sheet = null) }
        attempt {
            val undo = reminders.settings.deleteSaved(dialog.savedId)
            say(Message(Res.string.reminder_message_deleted, listOf(dialog.title), undo))
        }
    }

    fun dismissMessage(shown: Message) = local.update {
        if (it.message === shown) it.copy(message = null) else it
    }

    fun undo(shown: Message) {
        val undo = shown.undo ?: return
        dismissMessage(shown)
        attempt { reminders.undos.undo(undo) }
    }

    private fun typeMessage(type: ReminderType, isOn: Boolean, undo: GardenUndo): Message {
        val textRes = if (isOn) Res.string.reminder_message_type_on_none else Res.string.reminder_message_type_off_none
        return Message(textRes, listOf(MessageArg.Text(type.labelRes)), undo)
    }

    private fun say(message: Message) = local.update { it.copy(message = message) }

    /** Runs a write, and says so when it can't be saved. */
    private fun attempt(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: IllegalArgumentException) {
                say(Message(Res.string.reminder_message_save_failed))
            } catch (e: IllegalStateException) {
                say(Message(Res.string.reminder_message_save_failed))
            }
        }
    }

    private data class Timing(val isOn: Boolean, val zipCode: String?, val zone: String?, val form: ZoneFormState?)

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SettingsViewModel(
                    reminders = container.reminders,
                    store = container.notificationStore,
                    isBlocked = { container.notificationPermissions.isBlocked() },
                    currentDate = ::currentDate,
                    animations = container.animationSettings,
                    zones = container.timing.zones,
                    gardenNames = container.repository.gardens.all.map { list -> list.map { it.name } },
                )
            }
        }
    }
}
