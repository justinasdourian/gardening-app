package com.gardeningapp.ui.history

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HistoryScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var query = ""
    private var openedId: Long? = null

    private fun show(state: HistoryUiState) {
        composeRule.setContent {
            GardenTheme {
                HistoryScreen(state = state, onQueryChange = { query = it }, onItemClick = { openedId = it })
            }
        }
    }

    @Test
    fun `nothing grown yet explains what will show up, with no search`() {
        show(HistoryUiState(isLoaded = true))

        composeRule.onNodeWithText("Nothing grown yet").assertIsDisplayed()
        composeRule.onNodeWithText("Search crops").assertDoesNotExist()
    }

    @Test
    fun `opening a planting from the search puts the keyboard away`() {
        show(HistoryPreviewData.state)
        composeRule.onNodeWithText("Search crops").performClick().assertIsFocused()

        composeRule.onNodeWithText("Lacinato", substring = true).performClick()

        composeRule.onNodeWithText("Search crops").assertIsNotFocused()
    }

    @Test
    fun `rows sit under their year with their bed, dates and notes`() {
        show(HistoryPreviewData.state)

        composeRule.onNodeWithText("2027").assertIsDisplayed()
        composeRule.onNodeWithText("Lacinato", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Back fence · Since Aug 20 · 45 days", substring = true).assertExists()
        composeRule.onNodeWithText("Growing", substring = true).assertExists()
        composeRule.onNodeWithText("Bed 1 · Dec 10 – Jul 2, 2027 · 204 days", substring = true).assertExists()
        composeRule.onNodeWithText("No notes yet", substring = true).assertExists()
    }

    @Test
    fun `a crop planted today reads Planted today, not zero days`() {
        val today = HistoryPreviewData.growing.copy(plantedDate = LocalDate(2026, 12, 11), daysInGround = 0)
        show(HistoryUiState(isLoaded = true, hasHistory = true, years = listOf(HistoryYear(2026, listOf(today)))))

        composeRule.onNodeWithText("Back fence · Planted today", substring = true).assertExists()
        composeRule.onNodeWithText("0 days", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a crop planted and cleared on the same day reads Same day`() {
        val day = LocalDate(2026, 12, 11)
        val item = HistoryPreviewData.growing.copy(plantedDate = day, removedDate = day, daysInGround = 0)
        show(HistoryUiState(isLoaded = true, hasHistory = true, years = listOf(HistoryYear(2026, listOf(item)))))

        composeRule.onNodeWithText("Back fence · Dec 11 · Same day", substring = true).assertExists()
        composeRule.onNodeWithText("0 days", substring = true).assertDoesNotExist()
    }

    @Test
    fun `tapping an item opens that planting`() {
        show(HistoryPreviewData.state)

        composeRule.onNodeWithText("Lacinato", substring = true).performClick()

        assertEquals(1L, openedId)
    }

    @Test
    fun `a search with no match says so`() {
        show(HistoryUiState(isLoaded = true, query = "okra", hasHistory = true))

        composeRule.onNodeWithText("No crops match “okra”").assertIsDisplayed()
    }

    @Test
    fun `typing in the search field reports the text`() {
        show(HistoryPreviewData.state)

        composeRule.onNodeWithText("Search crops").performTextInput("kal")
        composeRule.waitForIdle()

        assertEquals("kal", query)
    }

    @Test
    fun `a crop sown today reads Sown today`() {
        val today = HistoryPreviewData.growing.copy(
            plantedDate = LocalDate(2026, 12, 11),
            daysInGround = 0,
            sowing = Sowing.Sown,
        )
        show(HistoryUiState(isLoaded = true, hasHistory = true, years = listOf(HistoryYear(2026, listOf(today)))))

        composeRule.onNodeWithText("Back fence · Sown today", substring = true).assertExists()
    }
}
