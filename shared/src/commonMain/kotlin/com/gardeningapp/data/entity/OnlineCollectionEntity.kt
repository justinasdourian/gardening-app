package com.gardeningapp.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A set of records saved together online: a garden, her seeds or her settings, as [kind] says. [accountId] is the account it was saved
 * to, [changeNumber] the server's last change this phone has, and [savedAt] when it was last saved, as the server
 * wrote it.
 */
@Entity(tableName = "online_collections")
data class OnlineCollectionEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val accountId: String,
    val changeNumber: Long,
    val savedAt: String?,
)
