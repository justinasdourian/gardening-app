package com.gardeningapp.data.online

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

/** Turns records to and from JSON. */
internal object RecordFormat {
    /** The format this version writes, and the newest it reads. */
    const val VERSION = 1

    private val json = Json {
        explicitNulls = false
        ignoreUnknownKeys = true
    }

    /** @throws NewerFormatException when the record holds something this version doesn't know. */
    fun read(record: OnlineRecord): Entry<RecordContents> {
        val kind = RecordKind.entries.firstOrNull { it.saved == record.kind } ?: throw NewerFormatException()
        val contents = try {
            json.decodeFromJsonElement(kind.serializer, record.contents)
        } catch (e: SerializationException) {
            throw NewerFormatException(e)
        } catch (e: IllegalArgumentException) {
            throw NewerFormatException(e)
        }
        if (contents is BedContents) BedShape.require(contents)
        return Entry(record.collectionId, record.id, contents)
    }

    fun write(entry: Entry<RecordContents>): OnlineRecord {
        val kind = entry.contents.kind

        @Suppress("UNCHECKED_CAST") // Each kind's serializer is for its own contents.
        val serializer = kind.serializer as KSerializer<RecordContents>
        val contents = json.encodeToJsonElement(serializer, entry.contents).jsonObject
        return OnlineRecord(entry.collectionId, entry.id, kind.saved, contents)
    }

    /** Stays the same while the contents do, whatever order their fields are in (64-bit FNV-1a). */
    fun fingerprint(contents: JsonObject): String {
        var hash = 0xcbf29ce484222325uL
        for (byte in sorted(contents).toString().encodeToByteArray()) {
            hash = (hash xor byte.toUByte().toULong()) * 0x100000001b3uL
        }
        return hash.toString(HEX)
    }

    private fun sorted(element: JsonElement): JsonElement = when (element) {
        is JsonObject -> JsonObject(element.keys.sorted().associateWith { sorted(element.getValue(it)) })
        is JsonArray -> JsonArray(element.map(::sorted))
        else -> element
    }

    private const val HEX = 16
}
