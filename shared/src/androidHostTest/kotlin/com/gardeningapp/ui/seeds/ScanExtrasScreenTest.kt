package com.gardeningapp.ui.seeds

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The duplicate hint, Scan to fill's lines and the scanned form's second button. */
@RunWith(RobolectricTestRunner::class)
class ScanExtrasScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var taps = 0

    private fun packet(id: Long, year: Int?) =
        SeedPacket(id, 1, "Tomato", "Cherokee Purple", year, SeedAmount.Low, null, "Baker Creek", null)

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        composeRule.setContent { GardenTheme { content() } }
    }

    @Test
    fun `one match names its year and opens from the whole hint`() {
        show { DuplicateHint(listOf(packet(1, 2024)), onClick = { taps++ }) }

        composeRule.onNodeWithContentDescription("You already have a 2024 Cherokee Purple packet. See packet.")
            .assertIsDisplayed()
            .performClick()

        assertEquals(1, taps)
    }

    @Test
    fun `one match with no year leaves the year out`() {
        show { DuplicateHint(listOf(packet(1, null)), onClick = {}) }

        composeRule.onNodeWithContentDescription("You already have a Cherokee Purple packet. See packet.")
            .assertIsDisplayed()
    }

    @Test
    fun `two or more matches are counted`() {
        show { DuplicateHint(listOf(packet(2, 2025), packet(1, 2024)), onClick = {}) }

        composeRule.onNodeWithContentDescription("You already have 2 Cherokee Purple packets. See them.")
            .assertIsDisplayed()
    }

    @Test
    fun `scan to fill says how many blank fields it filled`() {
        show { ScanFilledLine(count = 4) }

        composeRule.onNodeWithText("Filled in 4 blank fields from your photos.").assertIsDisplayed()
    }

    @Test
    fun `scan to fill says when it filled nothing`() {
        show { ScanFilledLine(count = 0) }

        composeRule.onNodeWithText("Your photos didn’t fill in any blank fields.").assertIsDisplayed()
    }

    @Test
    fun `a scanned form offers to scan the next packet`() {
        show { PacketFormButtons(canSave = true, onSave = {}, onSaveAndAddAnother = { taps++ }, isScanned = true) }

        composeRule.onNodeWithText("Save and scan another").performClick()

        assertEquals(1, taps)
    }
}
