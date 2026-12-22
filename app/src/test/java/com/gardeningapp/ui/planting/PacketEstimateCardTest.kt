package com.gardeningapp.ui.planting

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GrowingInfo
import com.gardeningapp.ui.theme.GardenTheme
import java.time.LocalDate
import java.util.Locale
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PacketEstimateCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val planting = PlantingPreviewData.garlic.copy(plantedDate = LocalDate.of(2026, 5, 20))

    @Before
    fun useEnglishDates() = Locale.setDefault(Locale.US)

    private fun show(today: String, maturity: DayRange? = DayRange(80)) {
        val packet = PlantingPreviewData.garlicPacket.copy(
            growing = GrowingInfo(maturity, DayRange(7, 14), "¼ in", "24–36 in"),
        )
        val date = LocalDate.parse(today)
        val shown = planting.copy(isPlanned = planting.plantedDate > date)
        composeRule.setContent {
            GardenTheme { PacketEstimateCard(shown, packet, date) }
        }
    }

    @Test
    fun `before the date it estimates and counts down`() {
        show(today = "2026-07-27")

        composeRule.onNodeWithText("From your 2026 Music packet").assertIsDisplayed()
        composeRule.onNodeWithText("Ready around Aug\u00A08").assertIsDisplayed()
        composeRule.onNodeWithText("In 12 days").assertIsDisplayed()
        composeRule.onNodeWithText("Based on the packet’s 80 days to maturity.").assertIsDisplayed()
        composeRule.onNodeWithText("24–36 in apart · ¼ in deep · Sprouts in 7–14 days").assertIsDisplayed()
    }

    @Test
    fun `after the date it stays the packet's estimate, with no countdown`() {
        show(today = "2026-08-20")

        composeRule.onNodeWithText("Packet estimate: ready around Aug\u00A08").assertIsDisplayed()
        composeRule.onNodeWithText("days ago", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a range counts down to its first date`() {
        show(today = "2026-07-27", maturity = DayRange(80, 110))

        composeRule.onNodeWithText("Ready Aug\u00A08 – Sep\u00A07").assertIsDisplayed()
        composeRule.onNodeWithText("In 12 days").assertIsDisplayed()
    }

    @Test
    fun `inside a range the countdown goes`() {
        show(today = "2026-08-20", maturity = DayRange(80, 110))

        composeRule.onNodeWithText("Ready Aug\u00A08 – Sep\u00A07").assertIsDisplayed()
        composeRule.onNodeWithText("In ", substring = true).assertDoesNotExist()
    }

    @Test
    fun `past a whole range it reads as the packet's estimate`() {
        show(today = "2026-10-01", maturity = DayRange(80, 110))

        composeRule.onNodeWithText("Packet estimate: ready Aug\u00A08 – Sep\u00A07").assertIsDisplayed()
    }

    @Test
    fun `a range in another year says the year once`() {
        show(today = "2027-01-05", maturity = DayRange(80, 110))

        composeRule.onNodeWithText("Packet estimate: ready Aug\u00A08 – Sep\u00A07,\u00A02026").assertIsDisplayed()
    }

    @Test
    fun `a planned planting says if planted`() {
        show(today = "2026-05-07")

        composeRule.onNodeWithText("Ready around Aug\u00A08, if planted May\u00A020").assertIsDisplayed()
    }

    @Test
    fun `a packet with no days to maturity shows its other facts and no date`() {
        show(today = "2026-07-27", maturity = null)

        composeRule.onNodeWithText("24–36 in apart · ¼ in deep · Sprouts in 7–14 days").assertIsDisplayed()
        composeRule.onNodeWithText("Ready", substring = true).assertDoesNotExist()
    }
}
