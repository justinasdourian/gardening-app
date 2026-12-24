package com.gardeningapp.proof

import androidx.room.Entity
import androidx.room.PrimaryKey

/** The one bed the proof screen saves. */
@Entity
data class ProofBed(@PrimaryKey val id: Long = 1, val name: String)
