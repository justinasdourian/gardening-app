package com.gardeningapp.ui.timing

import androidx.compose.runtime.Immutable
import com.gardeningapp.ui.components.ZoneCallbacks

/** Everything timing suggestions can ask for. */
@Immutable
data class TimingCallbacks(
    val onAsk: (plantingId: Long) -> Unit,
    /** From the map's tray, which shows the planting's details first. */
    val onAskFromTray: (plantingId: Long) -> Unit,
    val onAddFertilize: (plantingId: Long) -> Unit,
    val onDetailsClose: (plantingId: Long) -> Unit,
    val zone: ZoneCallbacks,
) {
    companion object {
        fun of(editor: TimingEditor) = TimingCallbacks(
            onAsk = editor::ask,
            onAskFromTray = editor::askFromTray,
            onAddFertilize = editor::addFertilize,
            onDetailsClose = editor::forgetFailure,
            zone = ZoneCallbacks(
                onZipChange = editor.zones::changeZip,
                onPickerOpen = editor.zones::openPicker,
                onPick = editor.zones::pick,
                onPickerClose = editor.zones::closePicker,
                onSave = editor::saveZone,
                onDismiss = editor.zones::close,
            ),
        )

        /** Does nothing. For previews and tests. */
        val None = TimingCallbacks({}, {}, {}, {}, ZoneCallbacks.None)
    }
}
