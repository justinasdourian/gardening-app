package com.gardeningapp.data.online

import kotlinx.serialization.json.JsonObject

/** One item as it is saved online: a bed, planting, packet and so on. [id] is its permanent ID. */
data class OnlineRecord(val collectionId: String, val id: String, val kind: String, val contents: JsonObject)
