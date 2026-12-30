package com.gardeningapp.ui.timing

import com.gardeningapp.data.Planting
import com.gardeningapp.data.timing.SuggestionResult
import com.gardeningapp.data.timing.TimingSuggestions
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_message_save_failed
import com.gardeningapp.shared.resources.suggestion_added
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.ZoneEditor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * The suggestion half of the map and To do: asking for timing, the ZIP code sheet the first time and the Fertilize
 * offer. It posts what happened, with Undo, to [message].
 */
class TimingEditor(
    private val timing: TimingSuggestions,
    private val scope: CoroutineScope,
    private val message: MutableStateFlow<Message?>,
    private val today: () -> LocalDate,
    private val plantingAt: (Long) -> Planting?,
    private val showDetails: (plantingId: Long) -> Unit,
) {
    val zones = ZoneEditor(timing.zones, scope)

    /** The planting the ZIP code sheet was opened for. */
    private var waiting: Long? = null

    val state: Flow<TimingState> = combine(timing.zones.isOn, timing.requests, zones.form, ::TimingState)

    fun askFromTray(plantingId: Long) {
        showDetails(plantingId)
        ask(plantingId)
    }

    /** Fills in the planting's dates, asking for her ZIP code first when there is no zone. */
    fun ask(plantingId: Long) {
        val planting = plantingAt(plantingId) ?: return
        scope.launch {
            val error = suggestionError(planting, state.first())
            if (isFinalError(error)) return@launch
            if (timing.zones.placeOfBed(planting.bedId).second == null) askZone(plantingId) else request(plantingId)
        }
    }

    fun saveZone() {
        val plantingId = waiting ?: return
        zones.save { scope.launch { request(plantingId) } }
    }

    fun addFertilize(plantingId: Long) {
        scope.launch {
            try {
                timing.addFertilize(plantingId, today())
            } catch (e: IllegalArgumentException) {
                // The planting was cleared or changed while its details were open.
                message.value = Message(Res.string.reminder_message_save_failed)
            }
        }
    }

    fun forgetFailure(plantingId: Long) = timing.forgetFailure(plantingId)

    private suspend fun request(plantingId: Long) {
        when (val result = timing.suggest(plantingId, today())) {
            is SuggestionResult.Added -> message.value = Message(Res.string.suggestion_added, undo = result.undo)
            SuggestionResult.NoZone -> askZone(plantingId)
            is SuggestionResult.Failed, SuggestionResult.Gone -> Unit
        }
    }

    /** Asks for the ZIP code of the garden the planting is in, which may not be the open one. */
    private suspend fun askZone(plantingId: Long) {
        val bedId = plantingAt(plantingId)?.bedId ?: return
        waiting = plantingId
        val (zipCode, zone) = timing.zones.placeOfBed(bedId)
        zones.open(zipCode, zone) { newZip, newZone -> timing.zones.setForBed(bedId, newZip, newZone) }
    }
}
