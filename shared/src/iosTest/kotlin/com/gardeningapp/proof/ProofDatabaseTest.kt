package com.gardeningapp.proof

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

class ProofDatabaseTest {
    @Test
    fun `a saved bed is there after the database is opened again`() = runTest {
        val path = NSTemporaryDirectory() + NSUUID().UUIDString + ".db"
        val first = openProofDatabase(path)
        first.beds().save(ProofBed(name = "Back fence"))
        first.close()

        val second = openProofDatabase(path)

        assertEquals("Back fence", second.beds().savedBed()?.name)
        second.close()
    }
}
