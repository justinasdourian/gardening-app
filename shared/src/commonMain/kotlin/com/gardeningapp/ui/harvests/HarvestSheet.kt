package com.gardeningapp.ui.harvests

/** The harvest sheet over everything else, if one is open. */
sealed interface HarvestSheet {
    data object None : HarvestSheet

    /** The log or edit sheet, with the delete question over it while [isConfirmingDelete]. */
    data class Open(val form: HarvestForm, val isConfirmingDelete: Boolean = false) : HarvestSheet
}
