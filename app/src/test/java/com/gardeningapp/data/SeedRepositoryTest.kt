package com.gardeningapp.data

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SeedRepositoryTest : DatabaseTestBase() {
    private val today = LocalDate.of(2026, 6, 1)
    private val clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC)

    private lateinit var garden: GardenRepository
    private lateinit var seeds: SeedRepository
    private var bedId = 0L

    @Before
    fun createRepositories() = runTest {
        garden = GardenRepository(db, preferences)
        seeds = SeedRepository(db, garden.crops, clock)
        bedId = garden.addBed("Herbs", 4, 4, BedPlacement(0, 0))
    }

    private fun draft(
        crop: String = "Tomato",
        variety: String? = "Sungold",
        year: Int? = 2026,
        seedCount: Int? = null,
        source: String? = null,
        notes: String? = null,
    ) = PacketDraft(crop, variety, year, SeedAmount.Full, seedCount, source, notes)

    private suspend fun plantFrom(packetId: Long, row: Int, on: LocalDate, crop: String = "Tomato"): Long =
        garden.plantFoot(bedId, row, 0, crop, plantedDate = on, seedPacketId = packetId, today = today)

    @Test
    fun `growing info is saved and read back`() = runTest {
        val growing = GrowingInfo(DayRange(60, 75), DayRange(7), " 1/4 in ", "18-36 in")

        val id = seeds.addPacket(draft().copy(growing = growing))

        val packet = seeds.observePackets().first().single { it.id == id }
        assertEquals(growing.copy(plantingDepth = "1/4 in"), packet.growing)
    }

    @Test
    fun `depth and spacing longer than 40 characters are refused`() = runTest {
        val long = "x".repeat(41)

        assertFailsWith<IllegalArgumentException> {
            seeds.addPacket(draft().copy(growing = GrowingInfo(plantingDepth = long)))
        }
        assertFailsWith<IllegalArgumentException> {
            seeds.addPacket(draft().copy(growing = GrowingInfo(spacing = long)))
        }
    }

    @Test
    fun `adding a packet creates a new crop and reuses an existing one`() = runTest {
        garden.plantFoot(bedId, 0, 0, "tomato", plantedDate = today, seedPacketId = null)

        val tomato = seeds.addPacket(draft(crop = "  TOMATO "))
        val basil = seeds.addPacket(draft(crop = "Basil", variety = null))

        val all = seeds.observePackets().first().associateBy { it.id }
        assertEquals("tomato", all.getValue(tomato).cropName)
        assertEquals("Basil", all.getValue(basil).cropName)
        assertEquals(SeedAmount.Full, all.getValue(basil).amount)
    }

    @Test
    fun `a packet with no variety, year or count is saved with nulls`() = runTest {
        val id = seeds.addPacket(draft(variety = " ", year = null, notes = "\n"))

        val packet = seeds.observePackets().first().single { it.id == id }

        assertNull(packet.variety)
        assertNull(packet.year)
        assertNull(packet.seedCount)
        assertNull(packet.notes)
    }

    @Test
    fun `year, seed count, source and notes limits are enforced`() = runTest {
        seeds.addPacket(draft(year = 1900, seedCount = 1))
        seeds.addPacket(draft(year = 2027, seedCount = 100_000, source = "x".repeat(100)))

        assertFailsWith<IllegalArgumentException> { seeds.addPacket(draft(year = 1899)) }
        assertFailsWith<IllegalArgumentException> { seeds.addPacket(draft(year = 2028)) }
        assertFailsWith<IllegalArgumentException> { seeds.addPacket(draft(seedCount = 0)) }
        assertFailsWith<IllegalArgumentException> { seeds.addPacket(draft(seedCount = 100_001)) }
        assertFailsWith<IllegalArgumentException> { seeds.addPacket(draft(source = "x".repeat(101))) }
        assertFailsWith<IllegalArgumentException> { seeds.addPacket(draft(notes = "n".repeat(5_001))) }
        assertFailsWith<IllegalArgumentException> { seeds.addPacket(draft(crop = " ")) }
    }

    @Test
    fun `setting the amount saves it and used-up packets are not offered`() = runTest {
        val id = seeds.addPacket(draft())
        assertEquals(listOf(id), seeds.packetsFor("tomato").map { it.id })

        seeds.setAmount(id, SeedAmount.Empty)

        assertEquals(SeedAmount.Empty, seeds.observePackets().first().single().amount)
        assertTrue(seeds.packetsFor("Tomato").isEmpty())
        assertTrue(seeds.packetsFor("Squash").isEmpty())
    }

    @Test
    fun `packets for a crop come newest year first`() = runTest {
        val old = seeds.addPacket(draft(year = 2023))
        val none = seeds.addPacket(draft(year = null))
        val new = seeds.addPacket(draft(year = 2026))

        assertEquals(listOf(new, old, none), seeds.packetsFor("Tomato").map { it.id })
    }

    @Test
    fun `a packet planted from can't be deleted`() = runTest {
        val id = seeds.addPacket(draft())
        plantFrom(id, row = 0, on = today)

        assertFailsWith<PacketPlantedFromException> { seeds.deletePacket(id) }

        assertEquals(1, seeds.observePackets().first().size)
    }

    @Test
    fun `deleting a packet unlinks planned and canceled plantings`() = runTest {
        val id = seeds.addPacket(draft())
        val planned = plantFrom(id, row = 0, on = today.plusDays(10))
        val canceled = plantFrom(id, row = 1, on = today.plusDays(20))
        garden.cancelPlan(canceled)

        seeds.deletePacket(id)

        assertTrue(seeds.observePackets().first().isEmpty())
        assertNull(garden.getPlanting(planned)?.seedPacketId)
        assertNull(garden.getPlanting(canceled)?.seedPacketId)
    }

    @Test
    fun `packet details list what was planted from it, newest first`() = runTest {
        val id = seeds.addPacket(draft())
        val first = plantFrom(id, row = 0, on = today.minusDays(5))
        val second = plantFrom(id, row = 1, on = today)
        plantFrom(id, row = 2, on = today.plusDays(3))

        val details = checkNotNull(seeds.observePacketDetails(id).first())

        assertEquals(listOf(second, first), details.plantedFrom.map { it.planting.id })
    }

    @Test
    fun `packet details become null once the packet is deleted`() = runTest {
        val id = seeds.addPacket(draft())
        plantFrom(id, row = 0, on = today.plusDays(3))
        assertEquals(id, seeds.observePacketDetails(id).first()?.packet?.id)

        seeds.deletePacket(id)

        assertNull(seeds.observePacketDetails(id).first())
    }

    @Test
    fun `a crop change is blocked once a planting links to the packet`() = runTest {
        val id = seeds.addPacket(draft())
        seeds.updatePacket(id, draft(crop = "Pepper", variety = null))
        plantFrom(id, row = 0, on = today, crop = "Pepper")

        assertFailsWith<PacketCropLockedException> { seeds.updatePacket(id, draft(crop = "Tomato")) }
        seeds.updatePacket(id, draft(crop = "pepper", variety = "Cayenne"))

        assertEquals("Cayenne", seeds.observePackets().first().single().variety)
    }

    @Test
    fun `a planting can't link to another crop's packet or a missing one`() = runTest {
        val packet = seeds.addPacket(draft(crop = "Tomato"))
        val basil = garden.plantFoot(bedId, 0, 0, "Basil", plantedDate = today, seedPacketId = null)

        assertFailsWith<IllegalArgumentException> { plantFrom(packet, row = 1, on = today, crop = "Basil") }
        assertFailsWith<IllegalArgumentException> { plantFrom(999, row = 1, on = today) }
        assertFailsWith<IllegalArgumentException> {
            garden.updatePlanting(
                basil,
                "Basil",
                null,
                Sowing.Planted,
                1,
                today,
                notes = null,
                seedPacketId = packet,
                today = today,
            )
        }
    }

    @Test
    fun `editing a planting can add and keep its packet link`() = runTest {
        val packet = seeds.addPacket(draft())
        val id = garden.plantFoot(bedId, 0, 0, "Tomato", plantedDate = today, seedPacketId = null)

        garden.updatePlanting(
            id,
            "Tomato",
            "Sungold",
            Sowing.Planted,
            1,
            today,
            notes = null,
            seedPacketId = packet,
            today = today,
        )

        assertEquals(packet, garden.getPlanting(id)?.seedPacketId)
    }

    @Test
    fun `the amount prompt is claimed once a day`() = runTest {
        val id = seeds.addPacket(draft())

        assertTrue(seeds.claimAmountPrompt(id, today))
        assertFalse(seeds.claimAmountPrompt(id, today))
        assertTrue(seeds.claimAmountPrompt(id, today.plusDays(1)))
        assertFalse(seeds.claimAmountPrompt(999, today))
    }
}
