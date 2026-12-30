package com.gardeningapp.ui.account

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.data.online.SaveStatus
import com.gardeningapp.ui.settings.SettingsCallbacks
import com.gardeningapp.ui.settings.SettingsPage
import com.gardeningapp.ui.settings.SettingsScreen
import com.gardeningapp.ui.settings.SettingsUiState
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AccountScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val available = AccountUiState(isAvailable = true)
    private var taps = mutableListOf<String>()

    private fun settings(account: AccountUiState, page: SettingsPage = SettingsPage.Main) {
        compose.setContent {
            GardenTheme {
                SettingsScreen(
                    state = SettingsUiState(today = LocalDate(2026, 7, 1), isLoaded = true, page = page),
                    callbacks = SettingsCallbacks.None.copy(
                        onCreateAccount = { taps += "create" },
                        onSignIn = { taps += "sign in" },
                        onOpenAccount = { taps += "account" },
                        onTryAgain = { taps += "try again" },
                    ),
                    account = account,
                )
            }
        }
    }

    @Test
    fun `without accounts Settings says nothing about them`() {
        settings(AccountUiState())

        compose.onNodeWithText("Create an account").assertDoesNotExist()
    }

    @Test
    fun `with no account the row creates one`() {
        settings(available)

        compose.onNodeWithText("Create an account").performClick()

        assertEquals(listOf("create"), taps)
    }

    @Test
    fun `signed out the row signs in`() {
        settings(available.copy(hasAccount = true))

        compose.onNodeWithText("Sign in").performClick()

        assertEquals(listOf("sign in"), taps)
    }

    @Test
    fun `signed in the row shows how saving is going and opens the account`() {
        settings(available.copy(isSignedIn = true, hasAccount = true, status = SaveStatus.Offline))

        compose.onNodeWithText("You’re offline").performClick()

        assertEquals(listOf("account"), taps)
    }

    @Test
    fun `without Google Play services the row says why`() {
        settings(available.copy(hasPlayServices = false))

        compose.onNodeWithText("You can’t sign in on this phone because it doesn’t have Google Play services.")
            .assertIsDisplayed()
    }

    @Test
    fun `the account page offers to try again only after a save failed`() {
        val signedIn = available.copy(isSignedIn = true, email = "robin@example.com", status = SaveStatus.Failed)
        settings(signedIn, SettingsPage.Account)

        compose.onNodeWithText("robin@example.com").assertIsDisplayed()
        compose.onNodeWithText("Heirloom will keep trying.").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()

        assertEquals(listOf("try again"), taps)
    }

    @Test
    fun `the offer has Not right now as the app opens and Back from Settings`() {
        compose.setContent {
            GardenTheme { AccountOfferScreen(AccountUiState(offer = AccountOffer.First), {}, {}) }
        }

        compose.onNodeWithText("Continue with Google").assertIsDisplayed()
        compose.onNodeWithText("Not right now").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
    }

    @Test
    fun `a failed sign-in says so`() {
        compose.setContent {
            GardenTheme {
                AccountOfferScreen(
                    AccountUiState(offer = AccountOffer.FromSettings, hasSignInFailed = true),
                    {},
                    {},
                )
            }
        }

        compose.onNodeWithText("Couldn’t sign in. Check your connection and try again.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").assertIsDisplayed()
        compose.onNodeWithText("Not right now").assertDoesNotExist()
    }

    @Test
    fun `a week offline can only be dismissed`() {
        compose.setContent { GardenTheme { UnsavedContent(AccountUiState(status = SaveStatus.Offline), {}, {}) } }

        compose.onNodeWithText("Dismiss").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()
    }
}
