package com.gardeningapp.data.online

import kotlinx.serialization.KSerializer

/** The kinds of record, in the order they are saved: what another one points at comes first. */
internal enum class RecordKind(val saved: String, val serializer: KSerializer<out RecordContents>) {
    Garden("garden", GardenContents.serializer()),
    Bed("bed", BedContents.serializer()),
    Crop("crop", CropContents.serializer()),
    Packet("packet", PacketContents.serializer()),
    SavedReminder("saved_reminder", SavedReminderContents.serializer()),
    Planting("planting", PlantingContents.serializer()),
    Reminder("reminder", ReminderContents.serializer()),
    Harvest("harvest", HarvestContents.serializer()),
    Settings("settings", SettingsContents.serializer()),
    Usual("usual_reminder", UsualContents.serializer()),
    Sowing("sowing", SowingContents.serializer()),
    PlantingAlert("planting_alert", PlantingAlertContents.serializer()),
    ReminderAlert("reminder_alert", ReminderAlertContents.serializer()),
}

internal val RecordContents.kind: RecordKind
    get() = when (this) {
        is GardenContents -> RecordKind.Garden
        is BedContents -> RecordKind.Bed
        is CropContents -> RecordKind.Crop
        is PacketContents -> RecordKind.Packet
        is SavedReminderContents -> RecordKind.SavedReminder
        is PlantingContents -> RecordKind.Planting
        is ReminderContents -> RecordKind.Reminder
        is HarvestContents -> RecordKind.Harvest
        is SettingsContents -> RecordKind.Settings
        is UsualContents -> RecordKind.Usual
        is SowingContents -> RecordKind.Sowing
        is PlantingAlertContents -> RecordKind.PlantingAlert
        is ReminderAlertContents -> RecordKind.ReminderAlert
    }
