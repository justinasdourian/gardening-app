package com.gardeningapp.data.timing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ZoneTableTest {

    @Test
    fun `a ZIP code in each of the four source files has its zone`() = runTest {
        val expected = mapOf("01001" to "6b", "99501" to "5a", "96701" to "12a", "00601" to "11b")

        val zones = expected.keys.associateWith { ZoneTable.zoneFor(it) }

        assertEquals(expected, zones)
    }

    @Test
    fun `an unknown or malformed ZIP code has no zone`() = runTest {
        assertNull(ZoneTable.zoneFor("00000"))
        assertNull(ZoneTable.zoneFor("1001"))
        assertNull(ZoneTable.zoneFor("abcde"))
    }
}
