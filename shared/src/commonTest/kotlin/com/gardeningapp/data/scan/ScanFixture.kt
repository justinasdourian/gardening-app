package com.gardeningapp.data.scan

import org.json.JSONArray
import org.json.JSONObject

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
    val name = "packet-%02d".format(number)
    val file = requireNotNull(ScanFixture::class.java.getResource("/scan/$name.json")) { "Missing fixture $name" }
    val json = JSONObject(file.readText())
    val expected = json.getJSONObject("expected")
    ScanFixture(
        name,
        expected.keys().asSequence().associateWith(expected::getString),
        lines(json.getJSONArray("front")),
        lines(json.getJSONArray("back")),
    )
}

/** Each line is `[text, left, top, right, bottom, angle]`. */
private fun lines(json: JSONArray): List<OcrLine> = List(json.length()) { index ->
    val line = json.getJSONArray(index)
    OcrLine(
        line.getString(0),
        line.getInt(1),
        line.getInt(2),
        line.getInt(3),
        line.getInt(4),
        line.getDouble(5).toFloat(),
    )
}
