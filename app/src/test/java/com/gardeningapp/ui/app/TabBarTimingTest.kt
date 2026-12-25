package com.gardeningapp.ui.app

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.GardenApplication
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.ui.seeds.SeedsRoute
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.yard.WelcomeStart
import com.gardeningapp.ui.yard.YardRoute
import com.gardeningapp.ui.yard.YardViewModel
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Checks every frame: the tab bar is there exactly when no tray or form is, never neither. The real routes, since
 * the bar once came back late because of how a route told the shell.
 */
@RunWith(RobolectricTestRunner::class)
class TabBarTimingTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<GardenApplication>()
    private var yard: YardViewModel? = null

    private fun show() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAppContainer provides app.container) {
                GardenTheme {
                    GardenApp(
                        seeds = { onTabBarHiddenProvide, requestedEditId, onRequestClear ->
                            SeedsRoute(onTabBarHiddenProvide, requestedEditId, onRequestClear)
                        },
                        garden = { onTabBarHiddenProvide, onOpenTodo, onOpenSettings ->
                            val viewModel: YardViewModel = viewModel(factory = YardViewModel.factory(app.container))
                            yard = viewModel
                            YardRoute(
                                onTabBarHiddenProvide = onTabBarHiddenProvide,
                                onLoad = {},
                                welcomeStart = WelcomeStart.ShowEnd,
                                onOpenTodo = onOpenTodo,
                                onOpenSettings = onOpenSettings,
                                link = null,
                                onLinkOpen = {},
                                viewModel = viewModel,
                            )
                        },
                        todo = { _, _ -> Text("Reminders") },
                        history = { _, _ -> Text("Past crops") },
                        settings = {},
                    )
                }
            }
        }
    }

    private fun tabs(): SemanticsNodeInteractionCollection =
        composeRule.onAllNodes(hasText("History") and isSelectable())

    private fun await(text: String) = composeRule.waitUntil(TIMEOUT_MILLIS) {
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    /** Steps one frame at a time until [marker] is shown or gone, checking the bar on each. */
    private fun assertBarTracks(marker: String, isShown: Boolean) {
        repeat(MAX_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            val isCovered = composeRule.onAllNodes(hasText(marker)).fetchSemanticsNodes().isNotEmpty()
            val hasBar = tabs().fetchSemanticsNodes().isNotEmpty()
            assertTrue(isCovered != hasBar, "frame $it: covered is $isCovered and the tab bar is $hasBar")
            if (isCovered == isShown) return
        }
        error("$marker never became ${if (isShown) "shown" else "hidden"}")
    }

    @Test
    fun `the tab bar leaves and returns in the same frame as a bed's tray`() {
        val bedId = runBlocking { app.container.repository.addBed("Herbs", 2, 5, BedPlacement(0, 0)) }
        show()
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.waitForIdle()
            yard?.uiState?.value?.beds?.isNotEmpty() == true
        }
        composeRule.mainClock.autoAdvance = false

        composeRule.runOnUiThread { requireNotNull(yard).editBed(bedId) }
        assertBarTracks("Rotate", isShown = true)
        composeRule.runOnUiThread { requireNotNull(yard).finishEditing() }
        assertBarTracks("Rotate", isShown = false)
    }

    @Test
    fun `the tab bar leaves and returns in the same frame as the packet form`() {
        show()
        composeRule.onNode(hasText("Seeds") and isSelectable()).performClick()
        await("Add your first packet")
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithText("Add your first packet").performClick()
        assertBarTracks("Add a packet", isShown = true)
        composeRule.onNodeWithContentDescription("Close").performClick()
        assertBarTracks("Add a packet", isShown = false)
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
        const val MAX_FRAMES = 30
    }
}
