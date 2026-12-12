package com.gardeningapp.ui.seeds

import com.gardeningapp.data.SeedAmount

/** The Add packet form. Year and count stay text while typed; they're checked on Save. */
data class PacketFormUiState(
    val cropName: String = "",
    val variety: String = "",
    val yearText: String = "",
    val countText: String = "",
    val amount: SeedAmount = SeedAmount.Full,
    val source: String = "",
    val notes: String = "",
    val isSaving: Boolean = false,
    val isYearInvalid: Boolean = false,
    val isCountInvalid: Boolean = false,
    val isSaveFailed: Boolean = false,
    /** Counts saves that left the form open, so the screen can put the cursor back on Crop. */
    val cropFocusTick: Int = 0,
    val cropSuggestions: List<String> = emptyList(),
    val varietySuggestions: List<String> = emptyList(),
    /** The oldest and newest year a packet may have. */
    val yearRange: IntRange = 0..0,
) {
    val canSave: Boolean get() = cropName.isNotBlank() && !isSaving
}

/**
 * A packet that was just saved, for the message that confirms it. [name] is its variety, or its crop.
 * [isAddingAnother] is true when the form stays open for the next one.
 */
data class SavedPacket(val name: String, val year: Int?, val isAddingAnother: Boolean = false)

/** The parts of the form a gardener fills in, for telling whether anything would be lost on close. */
internal data class PacketFormFields(
    val cropName: String,
    val variety: String,
    val yearText: String,
    val countText: String,
    val amount: SeedAmount,
    val source: String,
    val notes: String,
)

internal fun PacketFormUiState.fields() =
    PacketFormFields(cropName, variety, yearText, countText, amount, source, notes)
