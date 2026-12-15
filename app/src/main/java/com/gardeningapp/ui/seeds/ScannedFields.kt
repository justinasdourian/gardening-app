package com.gardeningapp.ui.seeds

import com.gardeningapp.data.GrowingInfo
import com.gardeningapp.data.scan.ScannedPacket

/** A scan as the form's text fields. The amount is the gardener's to say, so it stays Full. */
internal fun ScannedPacket.toFields(): PacketFormFields = PacketFormFields(
    cropName = crop.orEmpty(),
    variety = variety.orEmpty(),
    yearText = year?.toString().orEmpty(),
    countText = seedCount?.toString().orEmpty(),
    amount = PacketFormUiState().amount,
    source = source.orEmpty(),
    notes = notes.orEmpty(),
    growing = GrowingInfo(daysToMaturity, daysToEmerge, plantingDepth, spacing).toText(),
)

/**
 * These fields with [found]'s values where a field is blank or unchanged since [earlier] filled it. A value the
 * new scan didn't find leaves the field as it was.
 */
internal fun PacketFormFields.filledFrom(found: PacketFormFields, earlier: PacketFormFields?): PacketFormFields {
    fun pick(current: String, new: String, old: String?): String =
        if (new.isNotEmpty() && (current.isEmpty() || current == old)) new else current
    val before = earlier?.growing
    return copy(
        cropName = pick(cropName, found.cropName, earlier?.cropName),
        variety = pick(variety, found.variety, earlier?.variety),
        yearText = pick(yearText, found.yearText, earlier?.yearText),
        countText = pick(countText, found.countText, earlier?.countText),
        source = pick(source, found.source, earlier?.source),
        notes = pick(notes, found.notes, earlier?.notes),
        growing = GrowingText(
            daysToMaturity = pick(growing.daysToMaturity, found.growing.daysToMaturity, before?.daysToMaturity),
            daysToEmerge = pick(growing.daysToEmerge, found.growing.daysToEmerge, before?.daysToEmerge),
            plantingDepth = pick(growing.plantingDepth, found.growing.plantingDepth, before?.plantingDepth),
            spacing = pick(growing.spacing, found.growing.spacing, before?.spacing),
        ),
    )
}

/** What is still blank after a scan. */
internal fun PacketFormFields.report(): ScanReport = ScanReport(
    isCropMissing = cropName.isBlank(),
    unread = ScanField.entries.filter { field ->
        when (field) {
            ScanField.Variety -> variety
            ScanField.Year -> yearText
            ScanField.Source -> source
            ScanField.DaysToMaturity -> growing.daysToMaturity
            ScanField.DaysToEmerge -> growing.daysToEmerge
            ScanField.PlantingDepth -> growing.plantingDepth
            ScanField.Spacing -> growing.spacing
        }.isBlank()
    },
)
