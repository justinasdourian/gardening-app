package com.gardeningapp.ui.components

import kotlin.test.assertEquals
import org.junit.Test

class TidyMeasurementTest {
    @Test
    fun `a range gets an en dash and a space before its unit`() {
        assertEquals("18–36 in", tidyMeasurement("18-36in"))
        assertEquals("2–3 seeds per mound", tidyMeasurement("2-3 seeds per mound"))
    }

    @Test
    fun `fractions are set as fractions`() {
        assertEquals("¼ in", tidyMeasurement("1/4 in"))
        assertEquals("¼–½ in", tidyMeasurement("1/4-1/2in"))
        assertEquals("1½ in", tidyMeasurement("1-1/2 in"))
        assertEquals("1¼ in", tidyMeasurement("1 1/4 in"))
    }

    @Test
    fun `text already set, or with no measurement, is left alone`() {
        assertEquals("24–36 in", tidyMeasurement("24–36 in"))
        assertEquals("Just cover", tidyMeasurement("Just cover"))
        assertEquals("11/16 in", tidyMeasurement("11/16 in"))
    }
}
