package com.gardeningapp.data

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CropRepositoryTest : DatabaseTestBase() {
    private val today = LocalDate(2026, 6, 1)

    private lateinit var garden: GardenRepository
    private lateinit var seeds: SeedRepository
    private lateinit var crops: CropRepository
    private var bedId = 0L

    @Before
    fun createRepositories() = runTest {
        garden = GardenRepository(db, preferences)
        crops = garden.crops
        seeds = SeedRepository(db, crops)
        bedId = garden.addBed("Herbs", 4, 4, BedPlacement(0, 0))
    }

    private fun draft(crop: String = "Tomato", variety: String? = null, amount: SeedAmount = SeedAmount.Full) =
        PacketDraft(crop, variety, year = null, amount = amount, seedCount = null, source = null, notes = null)

    private suspend fun plant(row: Int, crop: String = "Tomato", variety: String? = null, on: LocalDate = today): Long =
        garden.plantFoot(bedId, row, 0, crop, variety, plantedDate = on, seedPacketId = null, today = today)

    private suspend fun packetVarieties() = seeds.observePackets().first().map { it.variety }

    @Test
    fun `every crop on a planting or a packet is listed by name, with packets on hand`() = runTest {
        seeds.addPacket(draft("Tomato"))
        seeds.addPacket(draft("Tomato", amount = SeedAmount.Empty))
        seeds.addPacket(draft("Basil", amount = SeedAmount.Empty))
        plant(0, "Tomatillo")

        assertEquals(
            listOf(CropSuggestion("Basil", 0), CropSuggestion("Tomatillo", 0), CropSuggestion("Tomato", 1)),
            crops.allCrops(),
        )
    }

    @Test
    fun `varieties come from plantings and packets once per spelling`() = runTest {
        plant(0, variety = "Sungold")
        seeds.addPacket(draft(variety = "sungold"))
        seeds.addPacket(draft(variety = "Sun Sugar"))
        seeds.addPacket(draft(variety = "Cherokee Purple"))

        assertEquals(listOf("Sun Sugar", "Sungold"), crops.suggestVarieties("TOMATO", "sun"))
        assertEquals(3, crops.suggestVarieties("Tomato", "").size)
        assertEquals(emptyList(), crops.suggestVarieties("Squash", ""))
    }

    @Test
    fun `a variety saves as the crop first spelled it, in plantings and packets`() = runTest {
        val first = plant(0, variety = "Sungold")
        val second = plant(1, variety = "  sungold ")
        val packet = seeds.addPacket(draft(variety = "SUNGOLD"))

        assertEquals("Sungold", garden.getPlanting(second)?.variety)
        assertEquals(listOf("Sungold"), packetVarieties())
        garden.updatePlanting(
            first,
            "Tomato",
            "sUNGOLD",
            Sowing.Planted,
            1,
            today,
            notes = null,
            seedPacketId = null,
            today = today,
        )
        assertEquals("Sungold", garden.getPlanting(first)?.variety)
        assertEquals(packet, seeds.observePackets().first().single().id)
    }

    @Test
    fun `editing the only row with a variety can fix its case`() = runTest {
        val planting = plant(0, variety = "sungold")
        val packet = seeds.addPacket(draft("Pepper", variety = "habanero"))

        garden.updatePlanting(
            planting,
            "Tomato",
            "Sungold",
            Sowing.Planted,
            1,
            today,
            notes = null,
            seedPacketId = null,
            today = today,
        )
        seeds.updatePacket(packet, draft("Pepper", variety = "Habanero"))

        assertEquals("Sungold", garden.getPlanting(planting)?.variety)
        assertEquals("Habanero", seeds.observePackets().first().single { it.id == packet }.variety)
    }

    @Test
    fun `the same variety name on another crop is not shared`() = runTest {
        plant(0, "Tomato", variety = "Early")
        val pepper = plant(1, "Pepper", variety = "early")

        assertEquals("early", garden.getPlanting(pepper)?.variety)
    }

    @Test
    fun `renaming a crop reaches plantings, packets and History`() = runTest {
        val id = plant(0)
        val packet = seeds.addPacket(draft())
        val cropId = checkNotNull(garden.getPlanting(id)).cropId

        crops.renameCrop(cropId, "  Tomatoes ")

        assertEquals("Tomatoes", garden.getPlanting(id)?.cropName)
        assertEquals("Tomatoes", garden.observeHistory().first().single().planting.cropName)
        assertEquals("Tomatoes", seeds.observePackets().first().single { it.id == packet }.cropName)
        assertEquals(listOf(CropSuggestion("Tomatoes", 1)), crops.allCrops())
    }

    @Test
    fun `a crop rename can change only the case, even for a non-ASCII name`() = runTest {
        val id = plant(0, "ÉCHALOTE")
        val cropId = checkNotNull(garden.getPlanting(id)).cropId

        crops.renameCrop(cropId, "Échalote")

        assertEquals("Échalote", garden.getPlanting(id)?.cropName)
    }

    @Test
    fun `renaming a crop onto another crop is blocked and blank is rejected`() = runTest {
        val tomato = checkNotNull(garden.getPlanting(plant(0, "Tomato"))).cropId
        plant(1, "Pepper")

        assertFailsWith<CropNameTakenException> { crops.renameCrop(tomato, " pepper") }
        assertFailsWith<IllegalArgumentException> { crops.renameCrop(tomato, "  ") }
        assertFailsWith<IllegalArgumentException> { crops.renameCrop(999, "Kale") }
        assertEquals("Tomato", garden.getPlanting(plant(2, "tomato"))?.cropName)
    }

    @Test
    fun `a crop nothing uses doesn't block a rename or show in the names list`() = runTest {
        val typo = plant(0, "Tomatoe")
        garden.updatePlanting(
            typo,
            "Tomato",
            null,
            sowing = Sowing.Planted,
            plantCount = 1,
            plantedDate = today,
            notes = null,
            seedPacketId = null,
            today = today,
        )
        val tomato = checkNotNull(garden.getPlanting(typo)).cropId

        assertEquals(listOf("Tomato"), crops.observeCropNames().first())
        crops.renameCrop(tomato, "Tomatoe")

        assertEquals(listOf("Tomatoe"), crops.observeCropNames().first())
        assertEquals("Tomatoe", garden.getPlanting(typo)?.cropName)
    }

    @Test
    fun `renaming a variety rewrites cleared and canceled plantings and packets of that crop only`() = runTest {
        val growing = plant(0, variety = "Sungold")
        val cropId = checkNotNull(garden.getPlanting(growing)).cropId
        val cleared = plant(1, variety = "sungold", on = today.minusDays(30))
        garden.clearSquare(cleared, today.minusDays(10), notes = null)
        val canceled = plant(2, variety = "Sungold", on = today.plusDays(5))
        garden.cancelPlan(canceled)
        seeds.addPacket(draft(variety = "Sungold"))
        seeds.addPacket(draft(variety = "Cherokee Purple"))
        val otherCrop = plant(3, "Pepper", variety = "Sungold")

        crops.renameVariety(cropId, "SUNGOLD", " Sun Gold ")

        assertEquals(
            listOf("Sun Gold", "Sun Gold", "Sun Gold"),
            listOf(growing, cleared, canceled).map {
                garden.getPlanting(it)?.variety
            },
        )
        assertEquals(listOf("Sun Gold", "Cherokee Purple"), packetVarieties())
        assertEquals("Sungold", garden.getPlanting(otherCrop)?.variety)
    }

    @Test
    fun `a variety rename can change only the case and is blocked onto another variety`() = runTest {
        val cropId = checkNotNull(garden.getPlanting(plant(0, variety = "sungold"))).cropId
        seeds.addPacket(draft(variety = "Cherokee Purple"))

        crops.renameVariety(cropId, "sungold", "Sungold")

        assertEquals("Sungold", garden.getPlanting(1)?.variety)
        assertFailsWith<VarietyNameTakenException> { crops.renameVariety(cropId, "Sungold", "cherokee purple") }
        assertFailsWith<IllegalArgumentException> { crops.renameVariety(cropId, "Sungold", " ") }
    }

    @Test
    fun `updating a packet can rename its variety everywhere or only on that packet`() = runTest {
        val planting = plant(0, variety = "Sungold")
        val packet = seeds.addPacket(draft(variety = "Sungold"))
        val other = seeds.addPacket(draft(variety = "Sungold"))

        seeds.updatePacket(other, draft(variety = "Sungold F1"))
        assertEquals("Sungold", garden.getPlanting(planting)?.variety)
        assertEquals(listOf("Sungold", "Sungold F1"), packetVarieties())

        seeds.updatePacket(packet, draft(variety = "Sun Gold"), renameVarietyEverywhere = true)

        assertEquals("Sun Gold", garden.getPlanting(planting)?.variety)
        assertEquals(listOf("Sun Gold", "Sungold F1"), packetVarieties())
    }

    @Test
    fun `renaming everywhere needs the same crop and a variety on the packet`() = runTest {
        val noVariety = seeds.addPacket(draft(variety = null))
        val packet = seeds.addPacket(draft(variety = "Sungold"))

        assertFailsWith<IllegalArgumentException> { seeds.updatePacket(noVariety, draft(variety = "X"), true) }
        assertFailsWith<IllegalArgumentException> { seeds.updatePacket(packet, draft("Pepper", "Sungold"), true) }
        assertNull(seeds.observePackets().first().single { it.id == noVariety }.variety)
    }

    @Test
    fun `variety usage counts other packets and plantings of that variety`() = runTest {
        val cropId = checkNotNull(garden.getPlanting(plant(0, variety = "Sungold"))).cropId
        val mine = seeds.addPacket(draft(variety = "sungold"))
        seeds.addPacket(draft(variety = "Sungold"))
        seeds.addPacket(draft(variety = "Cherokee Purple"))

        assertEquals(
            VarietyUsage(packets = 1, plantings = 1),
            seeds.varietyUsage(cropId, "SUNGOLD", exceptPacketId = mine),
        )
        assertEquals(true, seeds.varietyUsage(cropId, "Unknown", mine).isUnused)
    }

    @Test
    fun `crop details count every packet and planting and merge a variety's spellings`() = runTest {
        val cropId = checkNotNull(garden.getPlanting(plant(0, variety = "Sungold"))).cropId
        val cleared = plant(1, variety = "Sungold", on = today.minusDays(30))
        garden.clearSquare(cleared, today.minusDays(10), notes = null)
        val canceled = plant(2, variety = "Sungold", on = today.plusDays(5))
        garden.cancelPlan(canceled)
        plant(3)
        seeds.addPacket(draft(variety = "Sungold", amount = SeedAmount.Empty))
        seeds.addPacket(draft(variety = "Cherokee Purple"))

        val details = checkNotNull(crops.observeCropDetails(cropId).first())

        assertEquals(listOf("Cherokee Purple", "Sungold"), details.varieties.map { it.name })
        assertEquals(2, details.packets)
        assertEquals(4, details.plantings)
        val sungold = details.varieties.last()
        assertEquals(1, sungold.packets)
        assertEquals(3, sungold.plantings)
    }

    @Test
    fun `a variety opens its newest packet, or its newest planting that isn't canceled when it has no packet`() =
        runTest {
            val cropId = checkNotNull(garden.getPlanting(plant(0, variety = "Roma", on = today.minusDays(20)))).cropId
            val newerRoma = plant(1, variety = "Roma", on = today.minusDays(3))
            val canceledRoma = plant(2, variety = "Roma", on = today.plusDays(9))
            garden.cancelPlan(canceledRoma)
            seeds.addPacket(draft(variety = "Sungold").copy(year = 2024))
            val newer = seeds.addPacket(draft(variety = "Sungold").copy(year = 2025))
            seeds.addPacket(draft(variety = "Sungold").copy(year = null))

            val varieties = checkNotNull(crops.observeCropDetails(cropId).first()).varieties.associateBy { it.name }

            assertEquals(newer, varieties.getValue("Sungold").newestPacketId)
            assertNull(varieties.getValue("Roma").newestPacketId)
            assertEquals(newerRoma, varieties.getValue("Roma").newestPlantingId)
        }

    @Test
    fun `crop details follow a rename and are null for a crop that doesn't exist`() = runTest {
        val cropId = checkNotNull(garden.getPlanting(plant(0))).cropId

        crops.renameCrop(cropId, "Tomatoes")

        assertEquals("Tomatoes", crops.observeCropDetails(cropId).first()?.name)
        assertEquals(listOf("Tomatoes"), crops.observeCropNames().first())
        assertNull(crops.observeCropDetails(cropId + 1).first())
    }
}
