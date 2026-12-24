package com.gardeningapp.proof

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

/** A throwaway database in `proof.db`, separate from the garden's. */
@Database(entities = [ProofBed::class], version = 1, exportSchema = false)
@ConstructedBy(ProofDatabaseConstructor::class)
abstract class ProofDatabase : RoomDatabase() {
    abstract fun beds(): ProofBedDao
}

// Room generates the actual object for each target, which the compiler can't see from here.
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object ProofDatabaseConstructor : RoomDatabaseConstructor<ProofDatabase> {
    override fun initialize(): ProofDatabase
}
