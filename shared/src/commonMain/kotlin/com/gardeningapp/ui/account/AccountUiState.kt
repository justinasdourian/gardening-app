package com.gardeningapp.ui.account

import com.gardeningapp.data.online.LeftOutPlanting
import com.gardeningapp.data.online.SaveStatus
import com.gardeningapp.data.online.SignedOut
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.gardens.GardenSummary
import kotlin.time.Instant

/** What the account row, the Account page, the offer screen and the week-unsaved sheet show. */
data class AccountUiState(
    /** False where there are no accounts, so nothing about them shows. */
    val isAvailable: Boolean = false,
    val hasPlayServices: Boolean = true,
    val isSignedIn: Boolean = false,
    /** Whether she has an account this phone knows about, signed in or not. */
    val hasAccount: Boolean = false,
    val email: String? = null,
    val status: SaveStatus = SaveStatus.Idle,
    val lastSavedAt: Instant? = null,
    val offer: AccountOffer? = null,
    /** A garden of hers to draw on the offer screen, or null to show the Heirloom mark. */
    val picture: GardenSummary? = null,
    val isSigningIn: Boolean = false,
    val hasSignInFailed: Boolean = false,
    /** True once the app knows whether to open with an offer. */
    val isDecided: Boolean = false,
    /** Changes have waited a week and she hasn't been told. */
    val isLongUnsaved: Boolean = false,
    /** What to say in Settings after signing in from there. */
    val message: Message? = null,
    val loading: AccountLoading? = null,
    val dialog: AccountDialog? = null,
    /** The gardens to list after signing in joined two sets of them, or empty. */
    val joined: List<JoinedGarden> = emptyList(),
    val signedOutNotice: SignedOut? = null,
    val leftOut: List<LeftOutPlanting> = emptyList(),
    val gardenCount: Int = 0,
    /** Goes up each time catching up replaces what is on the phone. */
    val phoneVersion: Int = 0,
    val updateUrl: String = "",
)

/** A garden on the sheet after signing in. */
data class JoinedGarden(val summary: GardenSummary, val isFromAccount: Boolean, val wasRenamed: Boolean)
