package com.gardeningapp.ui.seeds

import com.gardeningapp.data.SeedAmount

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
    val cropSuggestions: List<String> = emptyList(),
    val varietySuggestions: List<String> = emptyList(),
    /** The oldest and newest year a packet may have. */
    val yearRange: IntRange = 0..0,
) {
    val canSave: Boolean get() = cropName.isNotBlank() && !isSaving
}

/** The question when a packet's variety changes: [from] to [to], also used by other packets and plantings. */
data class VarietyScopePrompt(val from: String, val to: String, val otherPackets: Int, val plantings: Int)

/**
 * A packet that was just saved, for the message that confirms it. [name] is its variety, or its crop.
 * [isAddingAnother] is true when the form stays open for the next one; [isEdit] when it was an edit, and
 * [isRenamedEverywhere] when the edit renamed its variety across the crop.
 */
data class SavedPacket(
    val name: String,
    val year: Int?,
    val isAddingAnother: Boolean = false,
    val isEdit: Boolean = false,
    val isRenamedEverywhere: Boolean = false,
)

/** The parts of the form a gardener fills in, for telling whether anything would be lost on close. */
internal data class PacketFormFields(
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
