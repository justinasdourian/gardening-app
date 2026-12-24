package com.gardeningapp.proof

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface ProofBedDao {
    @Upsert
    suspend fun save(bed: ProofBed)

    /** The saved bed, or null before the first save. */
    @Query("SELECT * FROM ProofBed LIMIT 1")
    suspend fun savedBed(): ProofBed?
}
