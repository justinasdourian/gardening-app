package com.gardeningapp.ui.account

import com.gardeningapp.data.online.AccountState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

class AccountOfferTest {
    private val first = LocalDate(2026, 5, 1)
    private val closed = AccountState(firstOfferDate = first, isFirstOfferClosed = true)

    private fun due(state: AccountState, days: Int = 7, hasPlanted: Boolean = true, fromNotification: Boolean = false) =
        offerDue(state, first + DatePeriod(days = days), hasPlanted, fromNotification)

    @Test
    fun `a new install or an update is offered an account at once`() {
        assertEquals(AccountOffer.First, due(AccountState(), days = 0, hasPlanted = false))
    }

    @Test
    fun `it comes back on day 7 and not before`() {
        assertNull(due(closed, days = 6))
        assertEquals(AccountOffer.Again, due(closed, days = 7))
    }

    @Test
    fun `it comes back only once and only if she has planted something`() {
        assertNull(due(closed, hasPlanted = false))
        assertNull(due(closed.copy(isSecondOfferClosed = true)))
    }

    @Test
    fun `it never covers what a notification opened`() {
        assertNull(due(closed, fromNotification = true))
        assertNull(due(AccountState(), fromNotification = true))
    }

    @Test
    fun `someone with an account is not offered one even when signed out`() {
        assertNull(due(AccountState(accountId = "account")))
    }
}
