package com.gardeningapp.ui.harvests

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.CelebratedCrop
import com.gardeningapp.data.HarvestCelebration
import com.gardeningapp.data.HarvestPlay
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
// The layer draws into bitmaps, which only native graphics can make.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HarvestAnimationLayerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val finished = mutableListOf<Long>()

    /** A first basket of a crop with no drawing, which shows its letter seal. */
    private fun animation(play: HarvestPlay = HarvestPlay.Basket(1)) = HarvestAnimation(
        id = 7,
        celebration = HarvestCelebration(play, listOf(CelebratedCrop("Zzyzx", null))),
        bedId = 1,
        area = BedArea.foot(0, 0),
    )

    @Test
    fun `it plays to the end, then says it is finished`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            GardenTheme { HarvestAnimationLayer(animation(), AnimationAnchor(), { finished += it }) }
        }

        composeRule.mainClock.advanceTimeBy(1_000)
        val whilePlaying = finished.toList()
        composeRule.mainClock.advanceTimeBy(2_000)

        assertEquals(emptyList(), whilePlaying)
        assertEquals(listOf(7L), finished.distinct())
    }

    @Test
    fun `leaving the screen finishes it, so it never starts again`() {
        var isShown by mutableStateOf(true)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            GardenTheme {
                if (isShown) {
                    HarvestAnimationLayer(animation(HarvestPlay.Pop(1)), AnimationAnchor(), { finished += it })
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(100)

        isShown = false
        composeRule.mainClock.advanceTimeBy(100)

        assertEquals(listOf(7L), finished)
    }

    @Test
    fun `with the phone's animations off it finishes at once`() {
        val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            GardenTheme { HarvestAnimationLayer(animation(), AnimationAnchor(), { finished += it }) }
        }
        composeRule.mainClock.advanceTimeBy(100)

        assertEquals(listOf(7L), finished.distinct())
    }

    @Test
    fun `a touch ends it and still reaches what was tapped`() {
        var taps = 0
        composeRule.setContent {
            Box(Modifier.endOnTouch(animation()) { finished += it }) {
                Box(Modifier.size(100.dp).testTag("planting").clickable { taps++ })
            }
        }

        composeRule.onNodeWithTag("planting").performClick()

        assertEquals(listOf(7L), finished)
        assertEquals(1, taps)
    }
}
