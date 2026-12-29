package com.gardeningapp.ui.yard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.IntSize
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.YardRect
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.PlantingOverlay
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CenterAfterChangeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val bed = YardPreviewData.beds.first()
    private val area = BedArea.foot(3, 1)
    private val before = YardPreviewData.state.copy(plantings = emptyMap())
    private val viewport = YardViewport().apply {
        resizeTo(IntSize(400, 800))
        configure(YardRect(0, 0, 10, 10), maxZoom = 100f, insets = Rect.Zero)
    }

    @Test
    fun `a saved planting is centered when the form closes before its outline goes`() {
        val sizing = YardMode.NewPlanting(bed.id, area)
        val form = PlantingForm(bed.id, "Bed", area, editingPlantingId = null, plantedDate = before.today)
        var state by mutableStateOf(before.copy(mode = sizing, plantingOverlay = PlantingOverlay.Form(form)))
        composeRule.setContent { CenterAfterChange(state, viewport, bottomCover = 0f) }

        state = before.copy(mode = sizing)
        composeRule.waitForIdle()
        state = before
        composeRule.waitForIdle()
        val saved = YardPreviewData.state.plantings.values.first().first().copy(id = 999, bedId = bed.id, area = area)
        state = before.copy(plantings = mapOf(bed.id to listOf(saved)))
        composeRule.waitForIdle()

        val middle = viewport.toYard(Offset(200f, 400f))
        assertEquals(feetOf(bed, area).center.x, middle.x, absoluteTolerance = 0.01f)
        assertEquals(feetOf(bed, area).center.y, middle.y, absoluteTolerance = 0.01f)
    }
}
