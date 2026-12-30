package com.gardeningapp.ui.account

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.gardeningapp.data.Garden
import com.gardeningapp.data.online.LeftOutPlanting
import com.gardeningapp.data.online.SaveStatus
import com.gardeningapp.data.online.SignedOut
import com.gardeningapp.ui.gardens.GardenSummary
import com.gardeningapp.ui.settings.SettingsCallbacks
import com.gardeningapp.ui.settings.SettingsPage
import com.gardeningapp.ui.settings.SettingsScreen
import com.gardeningapp.ui.settings.SettingsUiState
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.time.Instant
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
                        onSignOut = { taps += "sign out" },
                        onDeleteAccount = { taps += "delete" },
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

    @Test
    fun `the account page offers to sign out and to delete the account`() {
        settings(available.copy(isSignedIn = true, email = "robin@example.com"), SettingsPage.Account)

        compose.onNodeWithText("Sign out").performScrollTo().performClick()
        compose.onNodeWithText("Delete account").performScrollTo().performClick()

        assertEquals(listOf("sign out", "delete"), taps)
    }

    @Test
    fun `a phone another one took over from says which and offers to sign in`() {
        compose.setContent {
            GardenTheme { SignedOutContent(SignedOut.OtherPhone("Pixel 9"), 1, { taps += "sign in" }, {}) }
        }

        compose.onNodeWithText("Pixel 9", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Sign in with Google").performClick()

        assertEquals(listOf("sign in"), taps)
    }

    @Test
    fun `a deleted account offers nothing to sign in to`() {
        compose.setContent { GardenTheme { SignedOutContent(SignedOut.AccountDeleted, 2, {}, {}) } }

        compose.onNodeWithText("Sign in with Google").assertDoesNotExist()
        compose.onNodeWithText("Close").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a renamed garden can be renamed again, though not to a name already used`() {
        var renamed: Map<Long, String>? = null
        val gardens = listOf(joined(1, "Home", isFromAccount = true), joined(2, "Home 2", isFromAccount = false))
        compose.setContent { GardenTheme { JoinedGardensContent(gardens, onDone = { renamed = it }) } }

        compose.onNodeWithText("Home 2").performScrollTo().performTextReplacement("home")
        compose.onNodeWithText("Done").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("home").performTextReplacement("Plot")
        compose.onNodeWithText("Done").performScrollTo().performClick()

        assertEquals(mapOf(2L to "Plot"), renamed)
    }

    @Test
    fun `plantings that weren't added are listed with their bed`() {
        val beet = LeftOutPlanting("Beet", null, "Salad bed", LocalDate(2026, 7, 12), isSown = true)
        compose.setContent { GardenTheme { LeftOutContent(listOf(beet), onClose = {}) } }

        compose.onNodeWithText("Beet").assertIsDisplayed()
        compose.onNodeWithText("Salad bed", substring = true).assertIsDisplayed()
    }

    @Test
    fun `signing out warns of changes that were never saved`() {
        dialog(AccountDialog.SignOut(Instant.parse("2026-07-01T10:00:00Z"), isNeverSaved = true))

        compose.onNodeWithText("Sign out?").assertIsDisplayed()
        compose.onNodeWithText("Stay signed in").assertExists()
    }

    @Test
    fun `deleting asks first and confirms with Delete`() {
        dialog(AccountDialog.Delete)

        compose.onNodeWithText("Delete").performClick()

        assertEquals(listOf("delete"), taps)
    }

    @Test
    fun `an account that couldn't load offers to try again`() {
        compose.setContent {
            GardenTheme { AccountLoadingScreen(AccountLoading.Failed, { taps += "retry" }, {}, {}) }
        }

        compose.onNodeWithText("Try again").performClick()

        assertEquals(listOf("retry"), taps)
    }

    @Test
    fun `once this phone is taking over there is no Cancel`() {
        compose.setContent {
            GardenTheme { AccountLoadingScreen(AccountLoading.Finishing, {}, {}, {}) }
        }

        compose.onNodeWithText("Cancel").assertDoesNotExist()
    }

    private fun dialog(dialog: AccountDialog) {
        compose.setContent {
            GardenTheme {
                AccountDialogs(dialog, "robin@example.com", 1, AccountDialogCallbacks(onDelete = { taps += "delete" }))
            }
        }
    }

    private fun joined(id: Long, name: String, isFromAccount: Boolean) = JoinedGarden(
        GardenSummary(Garden(id, name, null, null), emptyList(), emptyList()),
        isFromAccount = isFromAccount,
        wasRenamed = !isFromAccount,
    )
}
