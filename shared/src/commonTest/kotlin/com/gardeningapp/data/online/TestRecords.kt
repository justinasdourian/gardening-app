package com.gardeningapp.data.online

import com.gardeningapp.data.Sowing
import com.gardeningapp.data.entity.SavedRecordEntity
import kotlinx.datetime.LocalDate

/** Records for merge and comparison tests: garden "home" with a 4 by 4 ft bed "bed", unless a test says otherwise. */
internal val DAY = LocalDate(2026, 5, 1)

internal fun record(collectionId: String, id: String, contents: RecordContents): OnlineRecord =
    RecordFormat.write(Entry(collectionId, id, contents))

internal fun garden(id: String = "home", name: String = "Home") =
    record(id, id, GardenContents(name, createdDate = DAY))

/** A 4 by 4 ft bed whose top-left corner is [feetAcross] feet across. */
internal fun bed(id: String = "bed", gardenId: String = "home", name: String = "A", feetAcross: Int = 0) =
    record(gardenId, id, BedContents(name, "Rectangle", 384, 384, feetAcross * 96 + 192, 192, 0))

/** A one-foot planting [feetAcross] feet into its bed. */
internal fun planting(
    id: String,
    crop: String = "Kale",
    feetAcross: Int = 0,
    gardenId: String = "home",
    bedId: String = "bed",
    notes: String? = null,
) = record(
    gardenId,
    id,
    PlantingContents(
        bedId = bedId,
        cropName = crop,
        areaLeft = feetAcross * 96,
        areaTop = 0,
        areaWidth = 96,
        areaHeight = 96,
        sowing = Sowing.Sown,
        plantedDate = DAY,
        notes = notes,
    ),
)

internal fun harvest(id: String, plantingId: String, gardenId: String = "home") =
    record(gardenId, id, HarvestContents(plantingId, DAY))

/** What the phone notes down once [records] are saved. */
internal fun saved(records: List<OnlineRecord>) = records.map {
    SavedRecordEntity(it.collectionId, it.id, it.kind, RecordFormat.fingerprint(it.contents), changeNumber = 7)
}

/**
 * [records] as the account hands them back, one collection for each. Anything in [since] that a collection no longer
 * holds is marked deleted, as the server marks it.
 */
internal fun account(
    records: List<OnlineRecord>,
    formatVersion: Int = 1,
    since: List<OnlineRecord> = emptyList(),
): List<DownloadedCollection> {
    val live = records.groupBy { it.collectionId }
    val held = records.mapTo(mutableSetOf()) { it.collectionId to it.id }
    val gone = since.filter { it.collectionId to it.id !in held }.groupBy { it.collectionId }
    return (live.keys + gone.keys).map { id ->
        DownloadedCollection(
            id = id,
            formatVersion = formatVersion,
            records = live[id].orEmpty(),
            deleted = gone[id].orEmpty().map { DeletedRecord(it.id, it.kind, change = 8) },
        )
    }
}

/** Where each record ended up, as "collection/id". */
internal fun MergeResult.places(): Set<String> = records.mapTo(mutableSetOf()) { "${it.collectionId}/${it.id}" }

internal fun MergeResult.entry(id: String): Entry<RecordContents> = RecordFormat.read(records.single { it.id == id })
