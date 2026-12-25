package com.gardeningapp.ui.harvests

import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class HarvestSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate(2026, 7, 20)
    private val lettuce = Planting(
        id = 1,
        bedId = 1,
        area = BedArea.foot(0, 0),
        cropId = 1,
        cropName = "Lettuce",
        variety = "Buttercrunch",
        sowing = Sowing.Planted,
        plantCount = 1,
        plantedDate = today.minusDays(60),
        removedDate = null,
        notes = null,
        seedPacketId = null,
        isCanceled = false,
    )
    private val harvest = Harvest(1, 1, today.minusDays(2), "A few")

    private fun show(form: HarvestForm, isAsking: Boolean = false, harvests: List<Harvest> = listOf(harvest)) {
        composeRule.setContent {
            GardenTheme {
                HarvestOverlay(
                    sheet = HarvestSheet.Open(form, isAsking),
                    planting = lettuce,
                    bedName = "Salad bed",
                    harvests = harvests,
                    today = today,
                    callbacks = HarvestCallbacks.None,
                    message = {},
                )
            }
        }
    }

    private fun newForm(isClearing: Boolean = false) =
        HarvestForm(plantingId = 1, harvestId = null, date = today, isClearing = isClearing)

    @Test
    fun `a new harvest offers to clear the planting, and the switch changes Save`() {
        show(newForm(isClearing = true))

        composeRule.onNodeWithText("Buttercrunch Lettuce · Salad bed").assertExists()
        composeRule.onNodeWithText("The planting came out the same day. It will move to History.").assertExists()
        composeRule.onNodeWithText("Save and clear").assertExists()
        composeRule.onNodeWithText("Delete harvest").assertDoesNotExist()
    }

    @Test
    fun `editing has Delete harvest and no Clear switch`() {
        show(HarvestForm(plantingId = 1, harvestId = 1, date = harvest.date))

        composeRule.onNodeWithText("Edit harvest").assertExists()
        composeRule.onNodeWithText("Delete harvest").assertExists()
        composeRule.onNodeWithText("Clear planting").assertDoesNotExist()
    }

    @Test
    fun `deleting the only harvest says the planting goes back to growing`() {
        show(HarvestForm(plantingId = 1, harvestId = 1, date = harvest.date), isAsking = true)

        composeRule.onNodeWithText(
            "This is your only harvest from Buttercrunch Lettuce. The planting will go back to growing.",
        ).assertExists()
    }

    @Test
    fun `deleting one of several names its day`() {
        val other = harvest.copy(id = 2, date = today)
        show(HarvestForm(plantingId = 1, harvestId = 1, date = today), isAsking = true, listOf(harvest, other))

        composeRule.onNodeWithText("The harvest from Sat, Jul 18 will be deleted.").assertExists()
    }

    @Test
    fun `the section shows the latest three until she asks for all, and a tap edits one`() {
        val harvests = (1L..5L).map { Harvest(it, 1, today.minusDays(10 - it), "Bowl $it") }
        var edited: Harvest? = null
        composeRule.setContent {
            GardenTheme {
                HarvestSection(1, harvests, today, onLog = {}, onEdit = { edited = it })
            }
        }

        composeRule.onNodeWithText("Bowl 2").assertDoesNotExist()
        composeRule.onNodeWithText("Show all 5 harvests").performClick()
        composeRule.onNodeWithText("Bowl 1").performClick()

        assertEquals(harvests.first(), edited)
    }

    @Test
    fun `the Clear switch is offered before her Start harvest day, but not before a logged harvest`() {
        val started = lettuce.copy(ownHarvestStartDate = today)

        fun offered(daysAgo: Long) =
            newForm().copy(date = today.minusDays(daysAgo)).offersClear(started, listOf(harvest))

        assertEquals(listOf(true, false), listOf(offered(2), offered(3)))
    }

    @Test
    fun `length is in days under two weeks, then weeks, and nothing under a day`() {
        var lengths = emptyList<String?>()
        composeRule.setContent {
            lengths = listOf(-1, 0, 1, 13, 14, 18).map { harvestLength(it) }
        }

        composeRule.runOnIdle {
            assertEquals(listOf(null, null, "1 day", "13 days", "2 weeks", "3 weeks"), lengths)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `Show all lines up with the heading above it`() {
        val harvests = (1L..5L).map { Harvest(it, 1, today.minusDays(10 - it), null) }
        composeRule.setContent {
            GardenTheme {
                HarvestSection(1, harvests, today, onLog = {}, onEdit = {})
            }
        }

        fun left(text: String) = composeRule.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot().left

        assertEquals(left("Harvests"), left("Show all 5 harvests"))
    }
}
