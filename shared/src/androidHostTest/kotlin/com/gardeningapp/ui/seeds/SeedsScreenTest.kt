package com.gardeningapp.ui.seeds

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class SeedsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var added: String? = null
    private var opened: Long? = null
    private var openedCrop: Long? = null

    private fun show(state: SeedsUiState, canScan: Boolean = false) {
        added = null
        opened = null
        openedCrop = null
        composeRule.setContent {
            GardenTheme {
                SeedsScreen(
                    state,
                    onQueryChange = {},
                    onAddPacket = { added = it },
                    onOpenCrop = { openedCrop = it },
                    onOpenPacket = { opened = it },
                    canScan = canScan,
                )
            }
        }
    }

    @Test
    @Config(qualifiers = "w375dp-h320dp", fontScale = 2f)
    fun `what was typed can still be added where the keyboard leaves little room`() {
        show(SeedsPreviewData.state.copy(query = "zzz", list = SeedList(emptyList(), hiddenUsedUp = 0)))

        // Searching, so the floating buttons are away.
        composeRule.onNodeWithText("zzz").performClick()
        composeRule.onNodeWithText("Add Zzz").performScrollTo().assertIsDisplayed().performClick()

        assertEquals("zzz", added)
    }

    @Test
    fun `with no packets the tab explains itself and offers the first packet`() {
        show(SeedsUiState(isLoaded = true))

        composeRule.onNodeWithText("No seeds yet").assertIsDisplayed()
        composeRule.onNodeWithText("Search seeds").assertDoesNotExist()
        composeRule.onNodeWithText("Add a packet").assertDoesNotExist()
        composeRule.onNodeWithText("Add your first packet").performClick()

        assertEquals("", added)
    }

    @Test
    fun `packets show under their crop with age, source and amount`() {
        show(SeedsPreviewData.state)

        composeRule.onNodeWithText("Tomato").assertIsDisplayed()
        composeRule.onNodeWithText("3 packets").assertIsDisplayed()
        composeRule.onNodeWithText("Sungold").assertIsDisplayed()
        composeRule.onNodeWithText("2025 · Baker Creek").assertIsDisplayed()
        composeRule.onNodeWithText("about 15 left").assertIsDisplayed()
        composeRule.onNodeWithText("No variety").assertIsDisplayed()
        composeRule.onNode(
            hasScrollToIndexAction(),
        ).performScrollToNode(hasText("1 used-up packet is hidden. Search to find it."))
        composeRule.onNodeWithText("1 used-up packet is hidden. Search to find it.").assertIsDisplayed()
        composeRule.onNodeWithText("Add a packet").performClick()

        assertEquals("", added)
    }

    @Test
    fun `leaving the search for a packet puts the keyboard away`() {
        show(SeedsPreviewData.state, canScan = true)
        composeRule.onNodeWithText("Search seeds").performClick().assertIsFocused()

        composeRule.onNodeWithText("Sungold").performClick()

        composeRule.onNodeWithText("Search seeds").assertIsNotFocused()
    }

    @Test
    fun `the floating buttons stay off the results while searching`() {
        show(SeedsPreviewData.state, canScan = true)

        composeRule.onNodeWithText("Search seeds").performClick()

        composeRule.onNodeWithText("Scan a packet").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Add a packet by typing").assertDoesNotExist()
    }

    @Test
    fun `a search with no match offers to add what was typed`() {
        show(SeedsPreviewData.state.copy(query = " okra ", list = SeedList(emptyList(), hiddenUsedUp = 0)))

        composeRule.onNodeWithText("No seeds match “okra”").assertIsDisplayed()
        composeRule.onNodeWithText("Add Okra").performClick()

        assertEquals("okra", added)
    }

    @Test
    fun `a used-up packet found by search is marked and shows no amount`() {
        val usedUp = SeedsPreviewData.packets.last()
        show(SeedsPreviewData.state.copy(query = "gem", list = seedList(listOf(usedUp), "gem")))

        composeRule.onNodeWithText("Little Gem").assertIsDisplayed()
        composeRule.onNodeWithText("Used up").assertIsDisplayed()
        composeRule.onNodeWithText("Empty").assertDoesNotExist()
    }

    @Test
    fun `when every packet is used up the list is empty but the tab is not first-run`() {
        val state = SeedsUiState(
            isLoaded = true,
            hasPackets = true,
            list = SeedList(emptyList(), hiddenUsedUp = 2),
        )
        show(state)

        composeRule.onNodeWithText("No seeds yet").assertDoesNotExist()
        composeRule.onNodeWithText("Search seeds").assertIsDisplayed()
    }

    @Test
    fun `tapping a packet opens it`() {
        show(SeedsPreviewData.state)

        composeRule.onNodeWithText("Sungold").performClick()

        assertEquals(1L, opened)
    }

    @Test
    fun `tapping a crop heading opens the crop`() {
        show(SeedsPreviewData.state)

        composeRule.onNodeWithText("Tomato").performClick()

        assertEquals(1L, openedCrop)
    }
}
