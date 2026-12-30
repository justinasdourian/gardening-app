package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.gardeningapp.data.entity.OnlineCollectionEntity
import com.gardeningapp.data.entity.SavedRecordEntity

/** What this phone has saved online. */
@Dao
interface OnlineDao {
    @Query("SELECT * FROM online_collections")
    suspend fun collections(): List<OnlineCollectionEntity>

    @Query("SELECT * FROM saved_records")
    suspend fun savedRecords(): List<SavedRecordEntity>

    @Upsert
    suspend fun put(collections: List<OnlineCollectionEntity>)

    @Upsert
    suspend fun putRecords(records: List<SavedRecordEntity>)

    @Query("DELETE FROM online_collections")
    suspend fun forgetCollections()

    @Query("DELETE FROM saved_records")
    suspend fun forgetRecords()

    @Query("DELETE FROM saved_records WHERE collectionId = :collectionId")
    suspend fun forgetRecordsIn(collectionId: String)
}
