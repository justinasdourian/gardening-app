package com.gardeningapp.data

import com.gardeningapp.data.entity.BedEntity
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
        assertEquals(listOf("Tomato"), reopened.observeYardPlantings().first().map { it.cropName })
    }

    @Test
    fun `an error partway through a transaction leaves nothing saved`() = runTest {
        assertFailsWith<IllegalStateException> {
            db.transaction {
                db.bedDao().insert(bed("First"))
                error("stopped partway")
            }
        }

        assertEquals(emptyList(), db.bedDao().getActive())
    }

    @Test
    fun `an error in a transaction inside another leaves nothing saved`() = runTest {
        assertFailsWith<IllegalStateException> {
            db.transaction {
                db.bedDao().insert(bed("Outer"))
                db.transaction {
                    db.bedDao().insert(bed("Inner"))
                    error("stopped inside")
                }
            }
        }

        assertEquals(emptyList(), db.bedDao().getActive())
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

    private fun bed(name: String) =
        BedEntity(name = name, rowCount = 8, columnCount = 4, yardX = 0, yardY = 0, quarterTurns = 0)

    private companion object {
        val DAY = kotlinx.datetime.LocalDate(2026, 4, 5)
    }
}
