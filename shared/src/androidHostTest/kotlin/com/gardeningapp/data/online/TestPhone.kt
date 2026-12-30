package com.gardeningapp.data.online

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.currentDate
import kotlinx.coroutines.test.TestScope

/** One phone with its own garden and sign-in, saving to [server]. */
internal class TestPhone(private val name: String, private val server: AccountClient, scope: TestScope) {
    val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        GardenDatabase::class.java,
    )
        .allowMainThreadQueries()
        .build()
    val preferences = BreakablePreferences()
    val auth = FakeSignIn()
    val garden = GardenRepository(db, preferences)
    val seeds = SeedRepository(db, garden.crops)
    val accounts = Accounts(
        platform = AccountPlatform(auth, server, { name }, saveLater = {}, scope = scope.backgroundScope),
        db = db,
        preferences = preferences,
        devicePreferences = InMemoryPreferences(),
        phoneId = { name },
    )

    suspend fun signIn(): SignInOutcome = accounts.signIn.signIn()

    suspend fun save(): Boolean = accounts.saver.save()

    suspend fun open(): Boolean = accounts.saver.refresh()

    suspend fun account(): AccountState = accounts.store.current()

    /** A bed with one planting of [crop] in its corner. */
    suspend fun addBed(name: String = "Herbs", crop: String = "Kale", across: Int = 0): Long {
        val bed = garden.addBed(name, 4, 4, BedPlacement(across, 0, 0))
        plant(bed, crop)
        return bed
    }

    suspend fun plant(bed: Long, crop: String, left: Int = 0) {
        garden.plant(
            bedId = bed,
            area = BedArea(left, 0, 96, 96),
            cropName = crop,
            plantedDate = currentDate(),
            seedPacketId = null,
            today = currentDate(),
        )
    }

    suspend fun addPacket(crop: String = "Kale") {
        seeds.addPacket(PacketDraft(crop, null, currentDate().year, SeedAmount.Full, null, null, null))
    }

    suspend fun bedNames(): List<String> = db.recordDao().beds().filter {
        it.archivedDate == null
    }.map { it.name }.sorted()

    suspend fun gardenNames(): List<String> =
        db.recordDao().gardens().filter { it.removedDate == null }.map { it.name }.sorted()

    fun close() = db.close()
}

/** Settings that can be made to stop taking writes, as when the app closes partway. */
internal class BreakablePreferences(private val stored: DataStore<Preferences> = InMemoryPreferences()) :
    DataStore<Preferences> by stored {
    var isBroken = false

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        check(!isBroken) { "Preferences are broken" }
        return stored.updateData(transform)
    }
}
