package com.gardeningapp.data.online

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenList
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.transaction
import kotlinx.datetime.LocalDate

/** Turns everything on the phone that is saved online into records, and records back into the phone's data. */
class RecordStore(
    private val db: GardenDatabase,
    preferences: DataStore<Preferences>,
    private val today: () -> LocalDate = ::currentDate,
) {
    private val gardens = GardenList(db, preferences, today)
    private val settings = SavedSettings(preferences)

    /**
     * Every record on the phone. Each garden is a collection under its own ID; [seedsId] and [settingsId] are the
     * collections for her seeds and settings, which must be the account's own once it has them.
     */
    suspend fun read(seedsId: String, settingsId: String): PhoneRecords {
        // A ZIP code still in settings belongs to a garden.
        gardens.openZone()
        val inSettings = settings.read()
        val rows = db.transaction { RecordReader(db, seedsId, settingsId).read() }
        val records = (rows + Entry(settingsId, SETTINGS_ID, inSettings)).map(RecordFormat::write)
        return PhoneRecords(records, seedsId, settingsId)
    }

    /**
     * Makes the phone hold exactly [records] in place of what [replacing] read, in one transaction. A row whose
     * permanent ID stays keeps its number ID, and a new one gets a number never used before. Nothing changes if
     * anything fails.
     *
     * [alongside] runs in the same transaction, so what it notes about these records is never out of step with them.
     *
     * @throws NewerFormatException when a record holds something this version can't keep.
     * @throws PhoneChangedException when she has changed something since [replacing] was read.
     */
    suspend fun write(records: List<OnlineRecord>, replacing: PhoneRecords, alongside: suspend () -> Unit = {}) {
        val entries = records.map(RecordFormat::read)
        val wasSettings = replacing.records.filter { it.kind == RecordKind.Settings.saved }
        val nowSettings = Entry(replacing.settingsId, SETTINGS_ID, settings.read())
        if (wasSettings != listOf(RecordFormat.write(nowSettings))) throw PhoneChangedException()
        db.transaction {
            // In the same transaction as the write, so nothing can be saved in between.
            val now = RecordReader(db, replacing.seedsId, replacing.settingsId).read().map(RecordFormat::write)
            if (now != replacing.records - wasSettings.toSet()) throw PhoneChangedException()
            RecordWriter(db, today()).write(entries)
            alongside()
        }
        entries.map { it.contents }.filterIsInstance<SettingsContents>().firstOrNull()?.let { settings.write(it) }
    }

    private companion object {
        const val SETTINGS_ID = "settings"
    }
}
