package com.gardeningapp.ui.components

/** The ZIP code and zone being entered. [zone] is null until the ZIP code is found or she picks one. */
data class ZoneFormState(
    val zipCode: String = "",
    val zone: String? = null,
    /** A whole ZIP code that the table doesn't have. */
    val isZipUnknown: Boolean = false,
    /** The list of zones is open. */
    val isPicking: Boolean = false,
) {
    val canSave: Boolean get() = zone != null
}
