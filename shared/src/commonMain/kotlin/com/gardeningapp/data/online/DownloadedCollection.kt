package com.gardeningapp.data.online

/** A garden, her seeds or her settings as downloaded, without the records the server marks deleted. */
data class DownloadedCollection(val id: String, val formatVersion: Int, val records: List<OnlineRecord>)
