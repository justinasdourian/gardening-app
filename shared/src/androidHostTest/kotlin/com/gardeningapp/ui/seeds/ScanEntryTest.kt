package com.gardeningapp.ui.seeds

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.ui.scan.ScanThumbnails
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Where scanning shows on the Seeds tab, and what the form says after a scan. */
@RunWith(RobolectricTestRunner::class)
class ScanEntryTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()

    private fun showSeeds(state: SeedsUiState) {
        composeRule.setContent {
            GardenTheme {
                SeedsScreen(
                    state,
                    onQueryChange = {},
                    onAddPacket = { events += "type" },
                    onOpenPacket = {},
                    onOpenCrop = {},
                    canScan = true,
                    onScan = { events += "scan" },
                )
            }
        }
    }

    private fun showSummary(report: ScanReport) {
        composeRule.setContent {
            GardenTheme {
                ScanSummary(ScanThumbnails(), report, onRetake = {}, onScanAgain = { events += "again" })
            }
        }
    }

    @Test
    fun `with packets the pill scans and the plus types one in`() {
        showSeeds(SeedsPreviewData.state)

        composeRule.onNodeWithText("Scan a packet").performClick()
        composeRule.onNodeWithContentDescription("Add a packet by typing").performClick()

        assertEquals(listOf("scan", "type"), events)
    }

    @Test
    fun `an empty tab offers the first scan or typing`() {
        showSeeds(SeedsUiState(isLoaded = true))

        composeRule.onNodeWithText("Scan your first packet").performClick()
        composeRule.onNodeWithText("Type it in").performClick()

        assertEquals(listOf("scan", "type"), events)
    }

    @Test
    fun `one missing field is named`() {
        showSummary(ScanReport(isCropMissing = false, unread = listOf(ScanField.Year)))

        composeRule.onNodeWithText("Couldn’t read the year. Type it in, or retake a photo.").assertIsDisplayed()
        composeRule.onNodeWithText("Scan again").performClick()

        assertEquals(listOf("again"), events)
    }

    @Test
    fun `several missing fields are listed, after the line about the crop`() {
        val unread = listOf(ScanField.Variety, ScanField.Year, ScanField.DaysToMaturity)
        showSummary(ScanReport(isCropMissing = true, unread = unread))

        composeRule.onNodeWithText("Couldn’t read the crop name. Type it in.").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Couldn’t read the variety, year or days to maturity. Type them in, or retake a photo.",
        ).assertIsDisplayed()
    }
}
