package com.gardeningapp.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A planting's packet, or a reminder's saved reminder, that was saved online but isn't on this phone. [recordId] is
 * the planting's or reminder's `uid` and [targetId] the missing one's, kept so that saving again doesn't clear it.
 */
@Entity(tableName = "kept_links")
data class KeptLinkEntity(@PrimaryKey val recordId: String, val targetId: String)
