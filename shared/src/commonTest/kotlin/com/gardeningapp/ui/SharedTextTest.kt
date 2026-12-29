package com.gardeningapp.ui

import com.gardeningapp.ResourceTest
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_scope_and
import com.gardeningapp.shared.resources.plant_count
import com.gardeningapp.shared.resources.yard_summary_separator
import com.gardeningapp.ui.components.toWholeNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

class SharedTextTest : ResourceTest() {
    @Test
    fun `separators keep their spaces`() = runTest {
        assertEquals(" · ", getString(Res.string.yard_summary_separator))
        assertEquals(" and ", getString(Res.string.packet_scope_and))
    }

    @Test
    fun `plurals pick the form for one and two`() = runTest {
        assertEquals("1 plant", getPluralString(Res.plurals.plant_count, 1, 1.toWholeNumber()))
        assertEquals("2 plants", getPluralString(Res.plurals.plant_count, 2, 2.toWholeNumber()))
    }

    @Test
    fun `a large number keeps its thousands separator`() = runTest {
        assertEquals("1,234 plants", getPluralString(Res.plurals.plant_count, 1234, 1234.toWholeNumber()))
    }
}
