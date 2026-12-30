package com.gardeningapp.data.online

import com.gardeningapp.data.Sowing
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val ROUNDS = 2000

/** Gardens changed at random on a phone and in the account, merged, and checked for what must always hold. */
class RandomMergeTest {
    private data class Garden(val id: String, val removed: Boolean = false)

    private data class Bed(val id: String, val garden: String, val spot: Int, val archived: Boolean = false)

    private data class Planting(
        val id: String,
        val bed: String,
        val spot: Int,
        val cleared: Boolean = false,
        val notes: String? = null,
    )

    private data class Harvest(val id: String, val planting: String)

    /** A yard that only ever changes the ways the app can change one. */
    private data class Yard(
        val gardens: List<Garden>,
        val beds: List<Bed>,
        val plantings: List<Planting>,
        val harvests: List<Harvest> = emptyList(),
    ) {
        fun records(): List<OnlineRecord> {
            val gardenOf = beds.associate { it.id to it.garden }
            return gardens.map {
                val removed = DAY.takeIf { _ -> it.removed }
                record(it.id, it.id, GardenContents(it.id, createdDate = DAY, removedDate = removed))
            } + beds.map {
                val contents = BedContents(it.id, "Rectangle", 384, 384, it.spot * 384 + 192, 192, 0)
                record(it.garden, it.id, contents.copy(archivedDate = DAY.takeIf { _ -> it.archived }))
            } + plantings.map {
                val contents = PlantingContents(
                    bedId = it.bed,
                    cropName = it.id,
                    areaLeft = it.spot * 96,
                    areaTop = 0,
                    areaWidth = 96,
                    areaHeight = 96,
                    sowing = Sowing.Sown,
                    plantedDate = DAY,
                    removedDate = DAY.takeIf { _ -> it.cleared },
                    notes = it.notes,
                )
                record(gardenOf.getValue(it.bed), it.id, contents)
            } + plantings.flatMap { planting ->
                harvests.filter { it.planting == planting.id }.map {
                    record(gardenOf.getValue(planting.bed), it.id, HarvestContents(it.planting, DAY))
                }
            }
        }

        fun changed(random: Random, side: String, step: Int): Yard {
            val live = gardens.filter { !it.removed }
            val standing = beds.filter { bed -> !bed.archived && live.any { it.id == bed.garden } }
            val growing = plantings.filter { planting -> !planting.cleared && standing.any { it.id == planting.bed } }
            val name = "$side$step"
            return when (random.nextInt(12)) {
                0 -> live.randomOrNull(random)?.let { remove(it.id, keepsHistory = random.nextBoolean()) }
                1 -> standing.randomOrNull(random)?.let { removeBed(it.id) }
                2 -> growing.randomOrNull(random)?.let { clear(it.id) }
                3 -> plantings.randomOrNull(random)?.let { delete(it.id) }
                4 -> growing.randomOrNull(random)?.let { edit(it.id, name) }
                5 -> live.randomOrNull(random)?.let { addBed(Bed(name, it.id, random.nextInt(SPOTS))) }
                6 -> standing.randomOrNull(random)?.let { addPlanting(Planting(name, it.id, random.nextInt(4))) }
                7 -> standing.randomOrNull(random)?.let { moveBed(it, live.random(random).id) }
                8 -> growing.randomOrNull(random)?.let { copy(harvests = harvests + Harvest(name, it.id)) }
                9 -> growing.randomOrNull(random)?.let { movePlanting(it, standing.random(random).id) }
                10 -> growing.randomOrNull(random)?.let { moveToNewBed(it, name, random.nextInt(SPOTS)) }
                else -> addGarden(Garden(name))
            } ?: this
        }

        private fun addGarden(garden: Garden) = copy(gardens = gardens + garden)

        /** Onto a free spot in another bed of its garden, as dragging it on the map does. */
        private fun movePlanting(planting: Planting, to: String): Yard? {
            val gardenOf = beds.associate { it.id to it.garden }
            if (to == planting.bed || gardenOf[to] != gardenOf[planting.bed]) return null
            val taken = plantings.filter { it.bed == to && !it.cleared }.map { it.spot }
            val spot = (0 until 4).firstOrNull { it !in taken } ?: return null
            val moved = planting.copy(bed = to, spot = spot)
            return copy(plantings = plantings.map { if (it.id == planting.id) moved else it })
        }

        /** Into a bed added for it, in the same garden. */
        private fun moveToNewBed(planting: Planting, name: String, spot: Int): Yard? {
            val garden = beds.first { it.id == planting.bed }.garden
            return addBed(Bed(name, garden, spot))?.movePlanting(planting, name)
        }

        /** Onto open ground in another garden, as the app moves one. */
        private fun moveBed(bed: Bed, to: String): Yard? {
            val taken = beds.filter { it.garden == to && !it.archived }.map { it.spot }
            val spot = (0 until SPOTS * 2).first { it !in taken }
            if (to == bed.garden) return null
            return copy(beds = beds.map { if (it.id == bed.id) it.copy(garden = to, spot = spot) else it })
        }

        /** Kept off other beds, as the app keeps them. */
        private fun addBed(bed: Bed): Yard? = copy(beds = beds + bed)
            .takeIf { beds.none { it.garden == bed.garden && !it.archived && it.spot == bed.spot } }

        private fun addPlanting(planting: Planting): Yard? = copy(plantings = plantings + planting)
            .takeIf { plantings.none { it.bed == planting.bed && !it.cleared && it.spot == planting.spot } }

        private fun edit(id: String, notes: String) =
            copy(plantings = plantings.map { if (it.id == id) it.copy(notes = notes) else it })

        private fun clear(id: String) =
            copy(plantings = plantings.map { if (it.id == id) it.copy(cleared = true) else it })

        private fun delete(id: String) = copy(
            plantings = plantings.filter { it.id != id },
            harvests = harvests.filter { it.planting != id },
        )

        private fun removeBed(id: String): Yard = if (plantings.none { it.bed == id }) {
            copy(beds = beds.filter { it.id != id })
        } else {
            copy(
                beds = beds.map { if (it.id == id) it.copy(archived = true) else it },
                plantings = plantings.map { if (it.bed == id) it.copy(cleared = true) else it },
            )
        }

        private fun remove(id: String, keepsHistory: Boolean): Yard? {
            if (gardens.count { !it.removed } < 2) return null
            val inIt = beds.filter { it.garden == id }.map { it.id }.toSet()
            val planted = plantings.filter { it.bed in inIt }
            if (!keepsHistory || planted.isEmpty()) {
                return Yard(
                    gardens.filter { it.id != id },
                    beds.filter { it.id !in inIt },
                    plantings - planted.toSet(),
                    harvests.filter { harvest -> planted.none { it.id == harvest.planting } },
                )
            }
            var yard: Yard = this
            inIt.forEach { yard = yard.removeBed(it) }
            return yard.copy(gardens = yard.gardens.map { if (it.id == id) it.copy(removed = true) else it })
        }

        companion object {
            const val SPOTS = 6
        }
    }

    private val base = Yard(
        gardens = listOf(Garden("home"), Garden("plot")),
        beds = listOf(Bed("one", "home", 0), Bed("two", "home", 1), Bed("three", "plot", 0)),
        plantings = listOf(Planting("kale", "one", 0), Planting("beet", "one", 1), Planting("chard", "three", 0)),
    )

    private fun Yard.after(random: Random, side: String): Yard {
        var yard = this
        repeat(random.nextInt(1, 6)) { yard = yard.changed(random, side, it) }
        return yard
    }

    @Test
    fun `after any merge the yard is one the app could have made`() {
        repeat(ROUNDS) { seed ->
            val random = Random(seed)
            val start = base.records()
            val phone = base.after(random, "phone").records()
            val online = base.after(random, "online").records()

            val result = mergeRecords(phone, account(online, since = start), saved(start))

            check(seed, start, phone, online, result)
            checkSavedAndOpenedAgain(seed, start + online, result)
        }
    }

    /** Once the merge is saved, the account holds it, and merging again must change nothing. */
    private fun checkSavedAndOpenedAgain(seed: Int, before: List<OnlineRecord>, result: MergeResult) {
        val kept = result.records
        val again = mergeRecords(kept, account(kept, since = before), saved(kept))

        assertEquals(kept.toSet(), again.records.toSet(), "seed $seed: the next open changed the yard")
        assertTrue(again.leftOut.isEmpty() && again.givenUp.isEmpty(), "seed $seed: the next open gave something up")
    }

    private fun check(
        seed: Int,
        start: List<OnlineRecord>,
        phone: List<OnlineRecord>,
        online: List<OnlineRecord>,
        result: MergeResult,
    ) {
        val entries = result.records.associate { it.id to RecordFormat.read(it) }
        val held = online.map { it.id }.toSet()
        for ((id, entry) in entries) {
            val planting = entry.contents as? PlantingContents ?: continue
            if (planting.removedDate != null) continue
            val bed = entries[planting.bedId]
            assertNotNull(bed, "seed $seed: $id has no bed")
            assertNull((bed.contents as BedContents).archivedDate, "seed $seed: $id is in an archived bed")
            val garden = entries[bed.collectionId]?.contents as? GardenContents
            assertNotNull(garden, "seed $seed: $id has no garden")
            assertNull(garden.removedDate, "seed $seed: $id is in a removed garden")
        }
        for ((id, entry) in entries) {
            val harvest = entry.contents as? HarvestContents ?: continue
            assertNotNull(entries[harvest.plantingId], "seed $seed: $id has no planting")
        }
        for (record in start.filter { it.id !in held }) {
            assertTrue(record.id !in entries, "seed $seed: ${record.id} came back after the account deleted it")
        }
        for (record in online) {
            val merged = entries[record.id]
            if (merged == null) {
                val isDeletedHere = start.any { it.id == record.id } && phone.none { it.id == record.id }
                // A harvest goes with its planting, when it is the phone that deleted that.
                val planting = (RecordFormat.read(record).contents as? HarvestContents)?.plantingId
                val isWithDeleted = planting != null && planting !in entries && phone.none { it.id == planting }
                assertTrue(
                    isDeletedHere || isWithDeleted,
                    "seed $seed: $record is in the account and gone\nphone=$phone",
                )
                continue
            }
            assertEquals(true, isEnded(RecordFormat.read(record)) <= isEnded(merged), "seed $seed: ${record.id}")
        }
        for (record in online.filter { isGrowing(it) }) {
            val mine = phone.firstOrNull { it.id == record.id }
            val isEndedHere = if (mine == null) start.any { it.id == record.id } else !isGrowing(mine)
            val merged = entries[record.id]?.contents as? PlantingContents
            if (!isEndedHere) {
                assertTrue(merged != null && merged.removedDate == null, "seed $seed: ${record.id} stopped growing")
            }
        }
        val given = result.givenUp.map { it.id }.toSet()
        for (record in phone.filter { it.id !in entries && it.id !in held }) {
            val isAccounted = record.id in given || start.any { it.id == record.id }
            assertTrue(isAccounted, "seed $seed: ${record.id} is neither kept nor given up")
        }
    }

    private fun isGrowing(record: OnlineRecord): Boolean {
        val planting = RecordFormat.read(record).contents as? PlantingContents
        return planting != null && planting.removedDate == null
    }

    private fun isEnded(entry: Entry<RecordContents>): Boolean = when (val contents = entry.contents) {
        is GardenContents -> contents.removedDate != null
        is BedContents -> contents.archivedDate != null
        is PlantingContents -> contents.removedDate != null
        else -> false
    }
}
