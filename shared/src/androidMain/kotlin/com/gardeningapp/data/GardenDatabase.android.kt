package com.gardeningapp.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration

/** All schema migrations, oldest first. */
val GardenDatabase.Companion.MIGRATIONS: Array<Migration>
    get() = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7,
        MIGRATION_7_8,
        MIGRATION_8_9,
        MIGRATION_9_10,
    )

/** The garden on this phone. No driver is set, so Room uses Android's own SQLite. */
fun GardenDatabase.Companion.build(context: Context): GardenDatabase =
    Room.databaseBuilder(context.applicationContext, GardenDatabase::class.java, NAME)
        .addMigrations(*MIGRATIONS)
        .build()
