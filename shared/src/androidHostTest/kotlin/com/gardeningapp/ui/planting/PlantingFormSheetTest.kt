package com.gardeningapp.ui.planting

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.seeds.SeedsPreviewData
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class PlantingFormSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val packets = SeedsPreviewData.packets.take(2)
    private val picks = mutableListOf<Long>()
    private val sowings = mutableListOf<Sowing>()
    private var newPackets = 0

    private fun form(
        cropName: String = "Tomato",
        sowing: Sowing? = null,
        seedPacketId: Long? = null,
        isEditing: Boolean = false,
    ) = PlantingForm(
        bedId = 1,
        bedName = "Bed 2",
        area = BedArea(0, 0, 28 * 8, 44 * 8),
        editingPlantingId = if (isEditing) 5 else null,
        plantedDate = PlantingPreviewData.today,
        cropName = cropName,
        sowing = sowing,
        packets = packets,
        seedPacketId = seedPacketId,
    )

    private fun show(form: PlantingForm) {
        composeRule.setContent {
            GardenTheme {
                PlantingFormSheet(
                    form = form,
                    today = PlantingPreviewData.today,
                    onCropNameChange = {},
                    onVarietyChange = {},
                    onSowingChange = { sowings += it },
                    onPlantCountChange = {},
                    onPlantedDateChange = {},
                    onNotesChange = {},
                    onPacketPick = { picks += it },
                    onNewPacketClick = { newPackets++ },
                    onCancel = {},
                    onSave = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w400dp-h900dp")
    fun `an open date picker stays open when the text size changes`() {
        var fontScale by mutableFloatStateOf(1f)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                GardenTheme {
                    PlantsAndDate(form(sowing = Sowing.Planted), PlantingPreviewData.today, {}, {})
                }
            }
        }
        composeRule.onNodeWithText("Planting date", substring = true).performClick()
        composeRule.onNodeWithText("OK").assertIsDisplayed()

        fontScale = 2f
        composeRule.waitForIdle()

        composeRule.onNodeWithText("OK").assertExists()
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp")
    fun `at default text a narrow phone keeps the planting date beside Plants`() {
        show(form(sowing = Sowing.Planted))

        val plants = composeRule.onNodeWithText("Plants").getUnclippedBoundsInRoot()
        val date = composeRule.onNodeWithText("Planting date", substring = true).getUnclippedBoundsInRoot()

        assertTrue(date.left > plants.right, "the date starts at ${date.left}, under Plants ending at ${plants.right}")
    }

    @Test
    @Config(qualifiers = "w400dp-h900dp", fontScale = 2f)
    fun `at large text the planting date goes under Plants, with the whole width`() {
        show(form(sowing = Sowing.Planted))

        val plants = composeRule.onNodeWithContentDescription(
            "More plants",
        ).performScrollTo().getUnclippedBoundsInRoot()
        val date = composeRule.onNodeWithText("Planting date", substring = true).getUnclippedBoundsInRoot()
        assertTrue(
            date.top >= plants.bottom,
            "the date starts at ${date.top}, beside Plants ending at ${plants.bottom}",
        )
    }

    @Test
    fun `a new planting names its bed and the area's size under the title`() {
        show(form())

        composeRule.onNodeWithText("What’s going in here?").assertIsDisplayed()
        composeRule.onNodeWithText("Bed 2 · 28 × 44 in").assertIsDisplayed()
    }

    @Test
    fun `the form has a notes field, labeled plainly and showing what was written`() {
        show(form(sowing = Sowing.Sown).copy(notes = "Second sowing"))

        composeRule.onNodeWithText("Notes").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Second sowing").assertIsDisplayed()
    }

    @Test
    fun `an edit has no size line`() {
        show(form(sowing = Sowing.Planted, isEditing = true))

        composeRule.onNodeWithText("Edit planting").assertIsDisplayed()
        composeRule.onNodeWithText("Bed 2 · 28 × 44 in").assertDoesNotExist()
    }

    @Test
    fun `neither sowing is picked and Save is off until one is`() {
        show(form())

        composeRule.onNodeWithText("Sown or planted").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sown").assertIsNotSelected()
        composeRule.onNodeWithText("Planted").assertIsNotSelected()
        composeRule.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun `picking a sowing reports it`() {
        show(form())

        composeRule.onNodeWithText("Sown").performScrollTo().performClick()

        assertEquals(listOf(Sowing.Sown), sowings)
    }

    @Test
    fun `planted shows the plant count and sown hides it`() {
        show(form(sowing = Sowing.Planted))
        composeRule.onNodeWithText("Plants").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Planted").assertIsSelected()
        composeRule.onNodeWithText("Save").assertIsEnabled()
    }

    @Test
    fun `sown hides the plant count`() {
        show(form(sowing = Sowing.Sown))

        composeRule.onNodeWithText("Plants").assertDoesNotExist()
    }

    @Test
    fun `a crop with packets lists them with a new packet button`() {
        show(form())

        composeRule.onNodeWithText("From your seeds (optional)").assertIsDisplayed()
        composeRule.onNodeWithText("New packet").performScrollTo().performClick()
        assertEquals(1, newPackets)
    }

    @Test
    fun `a picked packet shows alone with a button that clears it`() {
        val picked = packets.first()
        show(form(seedPacketId = picked.id))

        composeRule.onNodeWithText("New packet").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Don’t use the ${picked.variety} packet").performClick()

        assertEquals(listOf(picked.id), picks)
    }

    @Test
    fun `no crop yet means no seeds section`() {
        show(form(cropName = ""))

        composeRule.onNodeWithText("From your seeds (optional)").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h480dp", fontScale = 2f)
    fun `at large text the form scrolls to Save`() {
        show(form(sowing = Sowing.Sown))

        composeRule.onNodeWithText("Save").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the size under the title is the area as drawn on the map`() {
        show(form().copy(drawnArea = BedArea(0, 0, 44 * 8, 28 * 8)))

        composeRule.onNodeWithText("Bed 2 · 44 × 28 in").assertIsDisplayed()
    }
}
