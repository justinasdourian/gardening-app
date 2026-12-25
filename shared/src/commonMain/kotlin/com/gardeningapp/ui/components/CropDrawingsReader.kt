package com.gardeningapp.ui.components

import androidx.compose.ui.graphics.Color
import com.gardeningapp.ui.theme.CropPalette
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.float
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Reads the drawings of `composeResources/files/crop-drawings.json`. */
internal fun readCropDrawings(json: String): List<CropArt> = Json.parseToJsonElement(json).jsonArray.map(::readArt)

private fun readArt(element: JsonElement): CropArt {
    var name = ""
    var family = ""
    var isPlain = false
    var matches = emptyList<String>()
    var wash = Color.Unspecified
    var layers = emptyList<CropLayer>()
    for ((key, value) in element.jsonObject) {
        when (key) {
            "name" -> name = value.text()
            "family" -> family = value.text()
            "isPlain" -> isPlain = value.jsonPrimitive.boolean
            "matches" -> matches = value.jsonArray.map { it.text() }
            "wash" -> wash = color(value.text())
            "layers" -> layers = value.jsonArray.map { readLayer(it.jsonArray) }
            else -> error("Unknown drawing field $key")
        }
    }
    return CropArt(name, family, isPlain, matches, wash, layers)
}

/** A layer is `[kind, color, width, path]`. */
private fun readLayer(layer: JsonArray): CropLayer {
    val (kind, hex, width, path) = layer
    val color = color(hex.text())
    val lineWidth = width.jsonPrimitive.float
    return when (kind.text()) {
        // A shape: filled, with an Ink line around it.
        "S" -> CropLayer(path.text(), color, CropPalette.Line, lineWidth, CropLayerRole.Body)

        "L" -> CropLayer(path.text(), null, color, lineWidth, CropLayerRole.Body)

        "D" -> CropLayer(path.text(), null, color, lineWidth, CropLayerRole.Detail)

        "H" -> CropLayer(path.text(), null, color, lineWidth, CropLayerRole.Highlight)

        else -> error("Unknown layer kind $kind")
    }
}

private fun JsonElement.text(): String = jsonPrimitive.content

private const val OPAQUE = 0xFF000000

/** The opaque color written as `#RRGGBB`. */
private fun color(hex: String): Color = Color(OPAQUE or hex.removePrefix("#").toLong(radix = 16))
