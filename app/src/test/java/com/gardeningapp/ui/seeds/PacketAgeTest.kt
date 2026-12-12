package com.gardeningapp.ui.seeds

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class PacketAgeTest {
    @Test
    fun `a packet counts the whole years since its year`() {
        assertEquals(PacketAge(year = 2024, yearsOld = 2), packetAge(2024, currentYear = 2026))
        assertEquals(1, packetAge(2025, currentYear = 2026)?.yearsOld)
    }

    @Test
    fun `this year and next year both read as this year`() {
        assertEquals(true, packetAge(2026, currentYear = 2026)?.isThisYear)
        assertEquals(true, packetAge(2027, currentYear = 2026)?.isThisYear)
    }

    @Test
    fun `a packet without a year has no age`() {
        assertNull(packetAge(null, currentYear = 2026))
    }
}
