package com.gardeningapp.data.online

/** Everything on the phone at one moment, with the collections her seeds and settings were read into. */
data class PhoneRecords(val records: List<OnlineRecord>, val seedsId: String, val settingsId: String)
