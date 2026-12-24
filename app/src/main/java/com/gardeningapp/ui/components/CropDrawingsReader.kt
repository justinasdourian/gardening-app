package com.gardeningapp.ui.components

import android.util.JsonReader
import androidx.compose.ui.graphics.Color
import com.gardeningapp.ui.theme.CropPalette
import java.io.InputStream

/** Reads the drawings of `assets/crop-drawings.json`. */
internal fun readCropDrawings(input: InputStream): List<CropArt> =
    JsonReader(input.bufferedReader()).use { reader -> reader.readList { reader.readArt() } }

private fun JsonReader.readArt(): CropArt {
    var name = ""
    var family = ""
    var isPlain = false
    var matches = emptyList<String>()
    var wash = Color.Unspecified
    var layers = emptyList<CropLayer>()
    beginObject()
    while (hasNext()) {
        when (val key = nextName()) {
            "name" -> name = nextString()
            "family" -> family = nextString()
            "isPlain" -> isPlain = nextBoolean()
            "matches" -> matches = readList { nextString() }
            "wash" -> wash = color(nextString())
            "layers" -> layers = readList { readLayer() }
            else -> error("Unknown drawing field $key")
        }
    }
    endObject()
    return CropArt(name, family, isPlain, matches, wash, layers)
}

/** A layer is `[kind, color, width, path]`. */
private fun JsonReader.readLayer(): CropLayer {
    beginArray()
    val kind = nextString()
    val color = color(nextString())
    val width = nextDouble().toFloat()
    val path = nextString()
    endArray()
    return when (kind) {
        // A shape: filled, with an Ink line around it.
        "S" -> CropLayer(path, color, CropPalette.Line, width, CropLayerRole.Body)

        "L" -> CropLayer(path, null, color, width, CropLayerRole.Body)

        "D" -> CropLayer(path, null, color, width, CropLayerRole.Detail)

        "H" -> CropLayer(path, null, color, width, CropLayerRole.Highlight)

        else -> error("Unknown layer kind $kind")
    }
}

private fun <T> JsonReader.readList(item: () -> T): List<T> {
    val items = mutableListOf<T>()
    beginArray()
    while (hasNext()) items += item()
    endArray()
    return items
}

private const val OPAQUE = 0xFF000000

/** The opaque color written as `#RRGGBB`. */
private fun color(hex: String): Color = Color(OPAQUE or hex.removePrefix("#").toLong(radix = 16))
