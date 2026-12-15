package com.gardeningapp.data

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The packets already had of a crop and variety, for the duplicate hint. */
@RunWith(RobolectricTestRunner::class)
class MatchingPacketsTest : DatabaseTestBase() {
    private val clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC)
    private lateinit var seeds: SeedRepository

    @Before
    fun createRepository() {
        seeds = SeedRepository(db, GardenRepository(db, preferences).crops, clock)
    }

    private suspend fun add(crop: String = "Tomato", variety: String? = "Sungold", year: Int? = 2025): Long =
        seeds.addPacket(PacketDraft(crop, variety, year, SeedAmount.Full, null, null, null))

    private suspend fun matching(crop: String, variety: String, except: Long? = null): List<Long> =
        seeds.observeMatchingPackets(crop, variety, except).first().map { it.id }

    @Test
    fun `crop and variety match whatever the case and spacing`() = runTest {
        val id = add(variety = "Cherokee Purple")
        add(crop = "Pepper", variety = "Cherokee Purple")
        add(variety = "Sungold")

        assertEquals(listOf(id), matching(" tomato ", "cherokee   PURPLE"))
    }

    @Test
    fun `newest year comes first and a packet with no year last`() = runTest {
        val unknown = add(year = null)
        val old = add(year = 2023)
        val new = add(year = 2026)

        assertEquals(listOf(new, old, unknown), matching("Tomato", "Sungold"))
    }

    @Test
    fun `a blank variety matches only packets with none`() = runTest {
        val plain = add(variety = null)
        add(variety = "Sungold")

        assertEquals(listOf(plain), matching("Tomato", ""))
    }

    @Test
    fun `the packet being edited is left out`() = runTest {
        val edited = add(year = 2026)
        val other = add(year = 2025)

        assertEquals(listOf(other), matching("Tomato", "Sungold", except = edited))
    }
}
