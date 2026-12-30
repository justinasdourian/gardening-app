package com.gardeningapp.data

import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.GardenEntity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

class GardenDatabaseTest {
    private val folder = NSTemporaryDirectory() + NSUUID().UUIDString
    private var db = open()

    @AfterTest
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun `a saved garden is there after the database is closed and opened again`() = runTest {
        val bedId = repository().addBed("Back fence", 8, 4, BedPlacement(2, 3))
        repository().plantFoot(bedId, 0, 0, "Tomato", plantedDate = DAY)

        db.close()
        db = open()

        val reopened = repository()
        assertEquals(listOf("Back fence"), reopened.observeYard().first().map { it.name })
        assertEquals(listOf("Tomato"), reopened.observeAllPlantings().first().map { it.cropName })
    }

    @Test
    fun `an error partway through a transaction leaves nothing saved`() = runTest {
        assertFailsWith<IllegalStateException> {
            db.transaction {
                insertBed("First")
                error("stopped partway")
            }
        }

        assertEquals(emptyList(), db.bedDao().observeActive().first())
    }

    @Test
    fun `an error in a transaction inside another leaves nothing saved`() = runTest {
        assertFailsWith<IllegalStateException> {
            db.transaction {
                insertBed("Outer")
                db.transaction {
                    insertBed("Inner")
                    error("stopped inside")
                }
            }
        }

        assertEquals(emptyList(), db.bedDao().observeActive().first())
    }

    @Test
    fun `a watched list updates after the repository saves something`() = runTest {
        val lists = Channel<List<String>>(Channel.UNLIMITED)
        val watching = launch(Dispatchers.Default) {
            repository().observeYard().collect { beds -> lists.send(beds.map { it.name }) }
        }
        assertEquals(emptyList(), lists.receive())

        repository().addBed("Back fence", 8, 4, BedPlacement(0, 0))

        assertEquals(listOf("Back fence"), lists.receive())
        watching.cancel()
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun open(): GardenDatabase {
        NSFileManager.defaultManager.createDirectoryAtPath(folder, true, null, null)
        return openGardenDatabase(folder)
    }

    private fun repository() = GardenRepository(db, InMemoryPreferences())

    private suspend fun insertBed(name: String) {
        val gardenId = db.gardenDao().insert(
            GardenEntity(name = name, zipCode = null, zone = null, createdDate = DAY),
        )
        db.bedDao().insert(
            BedEntity(
                name = name,
                rowCount = 8,
                columnCount = 4,
                yardX = 0,
                yardY = 0,
                quarterTurns = 0,
                gardenId = gardenId,
            ),
        )
    }

    private companion object {
        val DAY = kotlinx.datetime.LocalDate(2026, 4, 5)
    }
}
