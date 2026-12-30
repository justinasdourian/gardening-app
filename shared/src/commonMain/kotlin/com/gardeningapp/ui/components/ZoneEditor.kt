package com.gardeningapp.ui.components

import com.gardeningapp.data.timing.ZoneSettings
import com.gardeningapp.data.timing.ZoneTable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val ZIP_LENGTH = 5

/** The ZIP code sheet's state and what she does in it. [form] is null while the sheet is closed. */
class ZoneEditor(private val zones: ZoneSettings, private val scope: CoroutineScope) {
    private val state = MutableStateFlow<ZoneFormState?>(null)
    val form: StateFlow<ZoneFormState?> = state.asStateFlow()

    /** Where [save] puts what she enters, when that isn't the open garden. */
    private var store: (suspend (zipCode: String?, zone: String) -> Unit)? = null

    /** Opens with what the open garden has, if anything. */
    fun open() {
        scope.launch {
            val zipCode = zones.zipCode.first().orEmpty()
            store = null
            state.value = ZoneFormState(zipCode = zipCode, zone = zones.zone.first())
        }
    }

    /** Opens filled in with [zipCode] and [zone], and saves through [save]. A null ZIP code keeps the saved one. */
    fun open(zipCode: String?, zone: String?, save: suspend (zipCode: String?, zone: String) -> Unit) {
        store = save
        state.value = ZoneFormState(zipCode = zipCode.orEmpty(), zone = zone)
    }

    fun close() {
        state.value = null
    }

    fun changeZip(typed: String) {
        val zipCode = typed.filter(Char::isDigit).take(ZIP_LENGTH)
        if (zipCode == state.value?.zipCode) return
        state.update { it?.copy(zipCode = zipCode, zone = null, isZipUnknown = false) }
        if (zipCode.length != ZIP_LENGTH) return
        scope.launch {
            val zone = ZoneTable.zoneFor(zipCode)
            // She may have typed something else while the table loaded.
            state.update { if (it?.zipCode == zipCode) it.copy(zone = zone, isZipUnknown = zone == null) else it }
        }
    }

    fun openPicker() = state.update { it?.copy(isPicking = true) }

    fun closePicker() = state.update { it?.copy(isPicking = false) }

    /** A zone picked by hand. Her ZIP code stays. */
    fun pick(zone: String) = state.update { it?.copy(zone = zone, isZipUnknown = false, isPicking = false) }

    /** Saves and closes the sheet, then runs [onSaved]. */
    fun save(onSaved: () -> Unit = {}) {
        val form = state.value?.takeIf { it.canSave } ?: return
        val zone = requireNotNull(form.zone) { "Save is off without a zone" }
        val custom = store
        close()
        scope.launch {
            // A zone picked for a ZIP code the table doesn't have is saved without it.
            val isKnown = form.zipCode.length == ZIP_LENGTH && ZoneTable.zoneFor(form.zipCode) != null
            when {
                custom != null -> custom(form.zipCode.takeIf { isKnown }, zone)
                isKnown -> zones.setZip(form.zipCode, zone)
                else -> zones.setZone(zone)
            }
            onSaved()
        }
    }
}
