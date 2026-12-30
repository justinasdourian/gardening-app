package com.gardeningapp.data.online

import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.Sowing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class RecordMergeTest {
    private val base = listOf(garden(), bed(), planting("kale"))

    private fun merge(phone: List<OnlineRecord>, online: List<OnlineRecord>, last: List<OnlineRecord> = base) =
        mergeRecords(phone, account(online, since = last), saved(last))

    private fun MergeResult.notes(id: String) = (entry(id).contents as PlantingContents).notes

    @Test
    fun `a change on one side is kept`() {
        val edited = listOf(garden(), bed(), planting("kale", notes = "new"))

        assertEquals("new", merge(phone = edited, online = base).notes("kale"))
        assertEquals("new", merge(phone = base, online = edited).notes("kale"))
    }

    @Test
    fun `when both sides changed a record the account's wins`() {
        val phone = listOf(garden(), bed(), planting("kale", notes = "phone"))
        val online = listOf(garden(), bed(), planting("kale", notes = "online"))

        assertEquals("online", merge(phone, online).notes("kale"))
    }

    @Test
    fun `a deletion on one side is kept`() {
        val without = listOf(garden(), bed())

        assertEquals(setOf("home/home", "home/bed"), merge(phone = without, online = base).places())
        assertEquals(setOf("home/home", "home/bed"), merge(phone = base, online = without).places())
    }

    @Test
    fun `a deletion loses to the account's edit`() {
        val edited = listOf(garden(), bed(), planting("kale", notes = "online"))

        assertEquals("online", merge(phone = listOf(garden(), bed()), online = edited).notes("kale"))
        assertEquals(2, merge(phone = edited, online = listOf(garden(), bed()), last = base).records.size)
    }

    @Test
    fun `a phone with nothing saved keeps both gardens and renames its own`() {
        val phone = listOf(garden("mine"), bed("mine-bed", "mine"))
        val online = listOf(garden(), bed())

        val result = mergeRecords(phone, account(online), emptyList())

        assertEquals("Home 2", (result.entry("mine").contents as GardenContents).name)
        assertEquals("Home", (result.entry("home").contents as GardenContents).name)
    }

    @Test
    fun `a phone's bed on taken ground moves and takes a free name`() {
        val online = base + bed("theirs", name = "B", feetAcross = 5)
        val phone = base + bed("mine", name = "B", feetAcross = 6)

        val result = merge(phone, online)

        val mine = result.entry("mine").contents as BedContents
        val theirs = result.entry("theirs").contents as BedContents
        assertEquals("Bed 1", mine.name)
        assertEquals("B", theirs.name)
        val isApart = kotlin.math.abs(mine.centerX - theirs.centerX) >= mine.width ||
            kotlin.math.abs(mine.centerY - theirs.centerY) >= mine.length
        assertEquals(true, isApart)
    }

    @Test
    fun `a phone's planting on a taken spot is left out with its harvests`() {
        val online = base + planting("chard", "Chard", feetAcross = 1)
        val phone = base + planting("beet", "Beet", feetAcross = 1) + harvest("pick", "beet")

        val result = merge(phone, online)

        assertEquals(listOf(LeftOutPlanting("Beet", null, "A", DAY, isSown = true)), result.leftOut)
        assertEquals(setOf("home/home", "home/bed", "home/kale", "home/chard"), result.places())
    }

    @Test
    fun `a phone's move of a planting onto a taken spot goes back`() {
        val online = base + planting("chard", "Chard", feetAcross = 1)
        val phone = listOf(garden(), bed(), planting("kale", feetAcross = 1))

        val result = merge(phone, online)

        assertEquals(0, (result.entry("kale").contents as PlantingContents).areaLeft)
        assertEquals(emptyList(), result.leftOut)
    }

    @Test
    fun `a phone's planting in a bed the account deleted is left out`() {
        val phone = base + bed("gone", name = "B", feetAcross = 8) + planting("beet", "Beet", bedId = "gone")
        val last = base + bed("gone", name = "B", feetAcross = 8)

        val result = merge(phone, online = base, last = last)

        assertEquals(listOf(LeftOutPlanting("Beet", null, "B", DAY, isSown = true)), result.leftOut)
        assertEquals(setOf("home/home", "home/bed", "home/kale"), result.places())
    }

    @Test
    fun `a bed deleted on the phone comes back for the account's planting in it`() {
        val last = listOf(garden(), bed())

        val result = merge(phone = listOf(garden()), online = base, last = last)

        assertEquals(setOf("home/home", "home/bed", "home/kale"), result.places())
    }

    @Test
    fun `crops with the same name become one and packets follow`() {
        val online = listOf(record("seeds", "theirs", CropContents("Kale")))
        val phone = listOf(
            record("seeds", "mine", CropContents("kale")),
            record("seeds", "packet", PacketContents("mine", amount = SeedAmount.Full)),
        )

        val result = merge(phone, online, last = emptyList())

        assertEquals(setOf("seeds/theirs", "seeds/packet"), result.places())
        assertEquals("theirs", (result.entry("packet").contents as PacketContents).cropId)
    }

    @Test
    fun `the account's reminder timing wins over the phone's`() {
        val online = listOf(record("settings", "THIN", UsualContents(isOn = true, days = 10)))
        val phone = listOf(record("settings", "THIN", UsualContents(isOn = false, days = 30)))

        val result = merge(phone, online, last = emptyList())

        assertEquals(online, result.records)
    }

    @Test
    fun `a moved bed is in one garden with everything on it`() {
        val gardens = listOf(garden(), garden("plot", "Plot"))
        val before = gardens + bed() + planting("kale") + harvest("pick", "kale")
        val after = gardens + bed(gardenId = "plot") + planting("kale", gardenId = "plot") +
            harvest("pick", "kale", gardenId = "plot")
        val moved = setOf("home/home", "plot/plot", "plot/bed", "plot/kale", "plot/pick")

        assertEquals(moved, merge(phone = after, online = before, last = before).places())
        assertEquals(moved, merge(phone = before, online = after, last = before).places())
    }

    @Test
    fun `a save stopped halfway through a move leaves one bed`() {
        val gardens = listOf(garden(), garden("plot", "Plot"))
        val before = gardens + bed() + planting("kale")
        val after = gardens + bed(gardenId = "plot") + planting("kale", gardenId = "plot")
        val halfway = before + bed(gardenId = "plot") + planting("kale", gardenId = "plot")
        val moved = setOf("home/home", "plot/plot", "plot/bed", "plot/kale")

        assertEquals(moved, merge(phone = after, online = halfway, last = before).places())
        assertEquals(4, mergeRecords(emptyList(), account(halfway), emptyList()).records.size)
    }

    @Test
    fun `an edit on the other side follows a moved bed`() {
        val gardens = listOf(garden(), garden("plot", "Plot"))
        val before = gardens + bed() + planting("kale")
        val moved = gardens + bed(gardenId = "plot") + planting("kale", gardenId = "plot")
        val edited = gardens + bed() + planting("kale", notes = "edited")

        for (result in listOf(merge(moved, edited, before), merge(edited, moved, before))) {
            assertEquals("plot", result.entry("kale").collectionId)
            assertEquals("plot", result.entry("bed").collectionId)
            assertEquals("edited", result.notes("kale"))
        }
    }

    @Test
    fun `a move taken back before the next save changes nothing`() {
        assertEquals(emptyList(), recordChanges(base, saved(base)))
    }

    @Test
    fun `a collection that wasn't downloaded deletes nothing`() {
        val result = mergeRecords(base, emptyList(), saved(base))

        assertEquals(setOf("home/home", "home/bed", "home/kale"), result.places())
    }

    @Test
    fun `a phone's new bed in a garden the account removed is archived with its history`() {
        val last = listOf(garden(), garden("plot", "Plot"))
        val removed = listOf(garden(), record("plot", "plot", GardenContents("Plot", removedDate = DAY)))
        val phone = last + bed(gardenId = "plot") + planting("kale", gardenId = "plot")

        val result = merge(phone, online = removed, last = last)

        assertEquals(DAY, (result.entry("bed").contents as BedContents).archivedDate)
        assertEquals(DAY, (result.entry("kale").contents as PlantingContents).removedDate)
        assertEquals(emptyList(), result.leftOut)
    }

    @Test
    fun `a phone's new bed in a garden the account deleted is left out`() {
        val last = listOf(garden(), garden("plot", "Plot"))
        val phone = last + bed(gardenId = "plot") + planting("kale", gardenId = "plot")

        val result = merge(phone, online = listOf(garden()), last = last)

        assertEquals(setOf("home/home"), result.places())
        assertEquals(listOf(LeftOutPlanting("Kale", null, "A", DAY, isSown = true)), result.leftOut)
        assertEquals(setOf("plot/bed", "plot/kale"), result.givenUp.map { "${it.collectionId}/${it.id}" }.toSet())
    }

    @Test
    fun `a planting the account has goes back to its old bed rather than being deleted`() {
        val online = base + bed("other", name = "B", feetAcross = 5) + planting("chard", "Chard", bedId = "other")
        val last = base + bed("other", name = "B", feetAcross = 5)
        val phone = listOf(garden(), bed(), bed("other", name = "B", feetAcross = 5), planting("kale", bedId = "other"))

        val result = merge(phone, online, last)

        assertEquals("bed", (result.entry("kale").contents as PlantingContents).bedId)
        assertEquals(emptyList(), result.leftOut)
    }

    @Test
    fun `a planting that took the old spot gives way to the one going back`() {
        val beet = planting("beet", "Beet", feetAcross = 1)
        val online = listOf(garden(), bed(), planting("kale"), beet, planting("chard", "Chard", feetAcross = 2))
        val phone = listOf(garden(), bed(), planting("kale", feetAcross = 2), planting("beet", "Beet", feetAcross = 0))

        val result = merge(phone, online, last = base + beet)

        assertEquals(0, (result.entry("kale").contents as PlantingContents).areaLeft)
        assertEquals(96, (result.entry("beet").contents as PlantingContents).areaLeft)
        assertEquals(emptyList(), result.leftOut)
    }

    @Test
    fun `a garden removed on the phone comes back for a bed the account added`() {
        val removed = listOf(record("home", "home", GardenContents("Home", createdDate = DAY, removedDate = DAY)))
        val online = listOf(garden(), bed("new", name = "B"))

        val result = merge(phone = removed, online = online, last = listOf(garden()))

        assertEquals(null, (result.entry("home").contents as GardenContents).removedDate)
        assertEquals(setOf("home/home", "home/new"), result.places())
    }

    @Test
    fun `a crop restored for a packet is combined with one of the same name`() {
        val crop = record("seeds", "old", CropContents("Tomato"))
        val renamed = record("seeds", "new", CropContents("Tomato"))
        val packet = record("seeds", "packet", PacketContents(cropId = "old", amount = SeedAmount.Full))

        val result = merge(phone = listOf(renamed), online = listOf(crop, packet), last = listOf(crop))

        assertEquals(1, result.records.count { it.kind == "crop" })
    }

    @Test
    fun `a planting cleared in a bed the account deleted is left out with it`() {
        val kale = record(
            "home",
            "kale",
            PlantingContents(
                "bed",
                "Kale",
                areaLeft = 0,
                areaTop = 0,
                areaWidth = 96,
                areaHeight = 96,
                sowing = Sowing.Sown,
                plantedDate = DAY,
                removedDate = DAY,
            ),
        )

        val result =
            merge(phone = listOf(garden(), bed(), kale), online = listOf(garden()), last = listOf(garden(), bed()))

        assertEquals(setOf("home/home"), result.places())
        assertEquals(listOf("kale"), result.givenUp.map { it.id })
    }

    @Test
    fun `a record the account deleted stays deleted whatever the phone changed`() {
        val edited = listOf(garden(), bed(), planting("kale", notes = "phone"))

        val result = merge(phone = edited, online = listOf(garden(), bed()))

        assertEquals(setOf("home/home", "home/bed"), result.places())
        assertEquals(listOf("kale"), result.givenUp.map { it.id })
    }

    @Test
    fun `a record that is missing without being marked deleted is sent again`() {
        val result = mergeRecords(base, account(listOf(garden(), bed())), saved(base))

        assertEquals(setOf("home/home", "home/bed", "home/kale"), result.places())
    }

    @Test
    fun `a planting in two gardens takes the copy in its bed's garden`() {
        val online = listOf(
            garden(),
            garden("plot", "Plot"),
            bed(gardenId = "plot"),
            planting("kale", notes = "old"),
            planting("kale", gardenId = "plot", notes = "new"),
        )

        val result = mergeRecords(emptyList(), account(online), emptyList())

        assertEquals("new", result.notes("kale"))
    }

    @Test
    fun `a newer format asks for an update`() {
        assertFailsWith<NewerFormatException> { mergeRecords(base, account(base, formatVersion = 2), emptyList()) }
    }

    @Test
    fun `an unknown kind or bed shape asks for an update`() {
        val round = bed().let {
            it.copy(contents = JsonObject(it.contents + ("shape" to JsonPrimitive("Circle"))))
        }
        val unknown = planting("kale").copy(kind = "trellis")

        assertFailsWith<NewerFormatException> { merge(base, listOf(garden(), round)) }
        assertFailsWith<NewerFormatException> { merge(base, listOf(garden(), bed(), unknown)) }
    }
}
