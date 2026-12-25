package com.gardeningapp.data.scan

import com.gardeningapp.testFile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** A spike packet's recognized text and what a person reads on it. The photos stay out of the repo. */
data class ScanFixture(
    val name: String,
    val expected: Map<String, String>,
    val front: List<OcrLine>,
    val back: List<OcrLine>,
)

private const val PACKETS = 23

/** The fixtures under `resources/scan`, in packet order. */
fun scanFixtures(): List<ScanFixture> = (1..PACKETS).map { number ->
    val name = "packet-" + number.toString().padStart(2, '0')
    val json = Json.parseToJsonElement(testFile("scan/$name.json")).jsonObject
    ScanFixture(
        name,
        json.getValue("expected").jsonObject.mapValues { it.value.jsonPrimitive.content },
        lines(json.getValue("front").jsonArray),
        lines(json.getValue("back").jsonArray),
    )
}

/** Each line is `[text, left, top, right, bottom, angle]`. */
private fun lines(json: JsonArray): List<OcrLine> = json.map { element ->
    val line = element.jsonArray.map { it.jsonPrimitive }
    OcrLine(line[0].content, line[1].int, line[2].int, line[3].int, line[4].int, line[5].float)
}
