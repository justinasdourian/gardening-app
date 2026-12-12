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
    /** The oldest and newest year a packet may have. */
    val yearRange: IntRange = 0..0,
) {
    val canSave: Boolean get() = cropName.isNotBlank() && !isSaving
}

/** A packet that was just saved, for the message that confirms it. [name] is its variety, or its crop. */
data class SavedPacket(val name: String, val year: Int?)
