package com.gardeningapp.ui.account

import com.gardeningapp.data.online.AccountState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** Why the Create an account screen is showing. */
enum class AccountOffer {
    /** The first time this version is opened. */
    First,

    /** A week later, once. */
    Again,
    FromSettings,
}

private const val DAYS_BEFORE_AGAIN = 7

/**
 * The offer to show as the app opens, if any. Neither is offered once she has an account, and neither covers what a
 * notification opened. The second waits a week, and until she has planted something.
 */
fun offerDue(state: AccountState, today: LocalDate, hasPlanted: Boolean, isFromNotification: Boolean): AccountOffer? {
    if (state.accountId != null || isFromNotification) return null
    if (!state.isFirstOfferClosed) return AccountOffer.First
    val first = state.firstOfferDate ?: return null
    val isDue = !state.isSecondOfferClosed && first.daysUntil(today) >= DAYS_BEFORE_AGAIN && hasPlanted
    return AccountOffer.Again.takeIf { isDue }
}
