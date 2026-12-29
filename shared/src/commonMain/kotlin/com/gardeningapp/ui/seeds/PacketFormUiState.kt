package com.gardeningapp.ui.seeds

import com.gardeningapp.data.CropSuggestion
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.scan_field_days_to_emerge
import com.gardeningapp.shared.resources.scan_field_days_to_maturity
import com.gardeningapp.shared.resources.scan_field_depth
import com.gardeningapp.shared.resources.scan_field_source
import com.gardeningapp.shared.resources.scan_field_spacing
import com.gardeningapp.shared.resources.scan_field_variety
import com.gardeningapp.shared.resources.scan_field_year
import org.jetbrains.compose.resources.StringResource

/**
 * The Add or Edit packet form. Year and count stay text while typed; they're checked on Save. [isCropLocked] is
 * true when plantings are linked to the packet being edited, so its crop can't change.
 */
data class PacketFormUiState(
    val cropName: String = "",
    val variety: String = "",
    val yearText: String = "",
    val countText: String = "",
    val amount: SeedAmount = SeedAmount.Full,
    val source: String = "",
    val notes: String = "",
    val growing: GrowingText = GrowingText(),
    val isMaturityInvalid: Boolean = false,
    val isEmergeInvalid: Boolean = false,
    val isSaving: Boolean = false,
    val isYearInvalid: Boolean = false,
    val isCountInvalid: Boolean = false,
    val isSaveFailed: Boolean = false,
    val isEditing: Boolean = false,
    val isCropLocked: Boolean = false,
    /** Set while the form asks whether a renamed variety changes everywhere. */
    val scopePrompt: VarietyScopePrompt? = null,
    /** Counts saves that left the form open, so the screen can put the cursor back on Crop. */
    val cropFocusTick: Int = 0,
    val cropSuggestions: List<CropSuggestion> = emptyList(),
    val varietySuggestions: List<String> = emptyList(),
    /** The oldest and newest year a packet may have. */
    val yearRange: IntRange = 0..0,
    /** Set once a scan has filled the Add form. */
    val scanReport: ScanReport? = null,
    /** What Scan to fill put in the Edit form's blank fields, or null before a scan. Other fields are blank. */
    val added: PacketFormFields? = null,
    /** Packets already had of this crop and variety, newest year first. */
    val matches: List<SeedPacket> = emptyList(),
) {
    val canSave: Boolean get() = cropName.isNotBlank() && !isSaving
}

/** The fields a scan is expected to find, apart from the crop. Most packets print no seed count. */
enum class ScanField(val labelRes: StringResource) {
    Variety(Res.string.scan_field_variety),
    Year(Res.string.scan_field_year),
    Source(Res.string.scan_field_source),
    DaysToMaturity(Res.string.scan_field_days_to_maturity),
    DaysToEmerge(Res.string.scan_field_days_to_emerge),
    PlantingDepth(Res.string.scan_field_depth),
    Spacing(Res.string.scan_field_spacing),
}

/** What the last scan left blank, for the lines above the form. */
data class ScanReport(val isCropMissing: Boolean, val unread: List<ScanField>)

/** The question when a packet's variety changes: [from] to [to], also used by other packets and plantings. */
data class VarietyScopePrompt(val from: String, val to: String, val otherPackets: Int, val plantings: Int)

/**
 * A packet that was just saved, for the message that confirms it. [name] is its variety, or its crop. [id] is
 * the new packet's, null after an edit.
 * [isAddingAnother] is true when the form stays open for the next one; [isEdit] when it was an edit, and
 * [isRenamedEverywhere] when the edit renamed its variety across the crop, and [isScanningAnother] when the camera
 * opens for the next one.
 */
data class SavedPacket(
    val name: String,
    val year: Int?,
    val id: Long? = null,
    val isAddingAnother: Boolean = false,
    val isEdit: Boolean = false,
    val isRenamedEverywhere: Boolean = false,
    val isScanningAnother: Boolean = false,
)

/** The parts of the form a gardener fills in, for telling whether anything would be lost on close. */
data class PacketFormFields(
    val cropName: String,
    val variety: String,
    val yearText: String,
    val countText: String,
    val amount: SeedAmount,
    val source: String,
    val notes: String,
    val growing: GrowingText,
)

internal fun PacketFormUiState.fields() =
    PacketFormFields(cropName, variety, yearText, countText, amount, source, notes, growing)
