package com.gardeningapp.data.timing

import com.gardeningapp.shared.resources.Res
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The 2023 USDA zone of each ZIP code, looked up on the phone. The data is the PRISM Group's, Oregon State University
 * (https://prism.oregonstate.edu); scripts/pack-zones.py packs it, and files/zip-zones.txt beside it has the credit.
 */
object ZoneTable {
    private val lock = Mutex()
    private var table: ByteArray? = null

    /** The zone of a five-digit ZIP code, such as "7b", or null when the table doesn't have it. */
    suspend fun zoneFor(zipCode: String): String? {
        if (zipCode.length != ZIP_LENGTH || !zipCode.all(Char::isDigit)) return null
        val bytes = lock.withLock { table ?: Res.readBytes(FILE).also { table = it } }
        return zoneAt(bytes, zipCode.toInt())
    }

    /** One byte per ZIP code: 0 when unknown, else twice the zone's number less one for "a" and none for "b". */
    private fun zoneAt(table: ByteArray, zipCode: Int): String? {
        val code = table[zipCode].toInt()
        if (code == 0) return null
        return "${(code + 1) / 2}${if (code % 2 == 1) "a" else "b"}"
    }

    private const val FILE = "files/zip-zones.bin"
    private const val ZIP_LENGTH = 5
}
