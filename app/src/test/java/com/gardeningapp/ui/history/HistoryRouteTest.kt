package com.gardeningapp.ui.history

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.GardenApplication
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plantFoot
import com.gardeningapp.ui.app.GardenApp
import com.gardeningapp.ui.theme.GardenTheme
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** History as the app runs it: the real routes and view models on the app's own repository. */
@RunWith(RobolectricTestRunner::class)
class HistoryRouteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val restoration = StateRestorationTester(composeRule)

    @Before
    fun showHistory() {
        val container = ApplicationProvider.getApplicationContext<GardenApplication>().container
        val repository = container.repository
        runBlocking {
            val bedId = repository.addBed("Back fence", 4, 4, BedPlacement(0, 0))
            repository.plantFoot(
                bedId,
                0,
                0,
                "Kale",
                "Lacinato",
                plantedDate = currentDate().minusDays(5),
                seedPacketId = null,
            )
        }
        restoration.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                GardenTheme {
                    GardenApp(
                        seeds = { _, _, _ -> Text("Seeds list") },
                        garden = { _, _, _ -> Text("Map") },
                        todo = { _, _ -> Text("Reminders") },
                        history = { tabTaps, onEditPacket -> HistoryRoute(tabTaps, onEditPacket) },
                        settings = {},
                    )
                }
            }
        }
        pressTab("History")
        await("Lacinato")
    }

    private fun pressTab(label: String) = composeRule.onNode(hasText(label) and isSelectable()).performClick()

    private fun await(text: String) = composeRule.waitUntil(TIMEOUT_MILLIS) {
        composeRule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun openDetails() {
        composeRule.onNodeWithText("Lacinato", substring = true).performClick()
        await("Still growing")
    }

    private fun pressBack() = composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun `back from details returns to the list with the search still there`() {
        composeRule.onNodeWithText("Search crops").performTextInput("kal")
        openDetails()

        pressBack()

        await("Lacinato")
        composeRule.onNodeWithText("kal").assertExists()
        composeRule.onNodeWithText("Still growing").assertDoesNotExist()
    }

    @Test
    fun `pressing the History tab shows the list again`() {
        openDetails()
        pressTab("Garden")

        pressTab("History")

        await("Lacinato")
        composeRule.onNodeWithText("Still growing").assertDoesNotExist()
    }

    @Test
    fun `open details survive the screen being recreated`() {
        openDetails()

        restoration.emulateSavedInstanceStateRestore()

        await("Still growing")
        composeRule.onNodeWithContentDescription("Back to History").assertExists()
    }

    @Test
    fun `notes saved from details show on them`() {
        openDetails()
        composeRule.onNodeWithText("Add notes").performScrollTo().performClick()
        await("How did it do?")
        composeRule.onNodeWithText("How did it do?").performTextInput("Worms in September")

        composeRule.onNodeWithText("Save").performClick()

        await("Edit notes")
        composeRule.onNodeWithText("Worms in September").assertExists()
    }

    @Test
    fun `the packet a planting came from opens over its details, on the History tab`() {
        val app = ApplicationProvider.getApplicationContext<GardenApplication>()
        runBlocking {
            val packetId = app.container.seeds.addPacket(
                PacketDraft("Kale", "Dino", 2025, SeedAmount.Full, null, null, null),
            )
            val bedId = app.container.repository.addBed("Side", 4, 4, BedPlacement(10, 0))
            app.container.repository.plantFoot(
                bedId,
                0,
                0,
                "Kale",
                "Dino",
                plantedDate = currentDate().minusDays(2),
                seedPacketId = packetId,
            )
        }
        pressTab("Garden")
        pressTab("History")
        await("Dino")
        composeRule.onNodeWithText("Dino", substring = true).performClick()
        await("Still growing")

        composeRule.onNodeWithText("Dino · 2025").performScrollTo().performClick()
        await("Edit packet")

        // The sheet opens over the details, on the History tab, so closing it leaves the planting being read.
        composeRule.onNodeWithContentDescription("Back to History").assertExists()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
