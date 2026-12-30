package com.gardeningapp.ui.yard

import kotlin.test.assertEquals
import org.junit.Test

class YardUiStateTest {
    @Test
    fun `the header counts only the garden on the map`() {
        val state = YardPreviewData.state
        val first = state.beds.first()

        val shown = state.copy(beds = listOf(first))

        assertEquals(shown.countsFor(first).planted, shown.plantedCount)
        assertEquals(shown.countsFor(first).planned, shown.plannedCount)
    }
}
