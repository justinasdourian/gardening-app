package com.gardeningapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.MarkPalette

private val MarkWidth = 88.dp

// The mark is drawn on its own 120 by 110 grid (docs/brand/heirloom/mark.svg), as the launcher icon renders it.
private const val MARK_WIDTH = 120f
private const val MARK_HEIGHT = 110f
private const val BODY_PATH =
    "M60 32C48 22 30 24 22 34C10 38 4 52 8 66C10 80 20 92 34 96C44 100 52 97 60 100C68 97 76 100 86 96" +
        "C100 92 110 80 112 66C116 52 110 38 98 34C90 24 72 22 60 32Z"
private const val RIBS_PATH =
    "M60 34C46 42 38 70 42 96M60 34C74 42 82 70 78 96M58 34C32 40 18 60 22 86M62 34C88 40 102 60 98 86"

// The calyx's 0.62 squash is baked into its points, as in the launcher icon.
private const val CALYX_PATH =
    "M60 16.98L63.2 27.27L80 25.97L65.2 31.05L72.4 40.54L60 33.41L47.6 40.54L54.8 31.05L40 25.97L56.8 27.27Z"
private const val STEM_PATH = "M60 26C60 19 62 15 67 12"
private const val OUTLINE_WIDTH = 3f
private const val CALYX_OUTLINE_WIDTH = 2.4f
private const val RIB_WIDTH = 2.4f
private const val STEM_WIDTH = 4f

/** The picture for an empty state: the Heirloom brand mark, drawn the way the launcher icon shows it. Decoration only. */
@Composable
fun HeirloomMark(modifier: Modifier = Modifier) {
    val (body, ribs) = remember { listOf(BODY_PATH, RIBS_PATH).map(::toPath) }
    val (calyx, stem) = remember { calyxPaths() }
    Canvas(modifier = modifier.width(MarkWidth).height(MarkWidth * MARK_HEIGHT / MARK_WIDTH)) {
        scale(size.width / MARK_WIDTH, pivot = Offset.Zero) {
            drawPath(body, MarkPalette.Roma)
            drawPath(body, MarkPalette.Ink, style = Stroke(OUTLINE_WIDTH, join = StrokeJoin.Round))
            drawPath(ribs, MarkPalette.Rib, style = Stroke(RIB_WIDTH, cap = StrokeCap.Round))
            drawCalyx(calyx, stem)
        }
    }
}

/** The mark's calyx and stem, on its grid. */
internal fun calyxPaths(): Pair<Path, Path> = toPath(CALYX_PATH) to toPath(STEM_PATH)

/** Draws [calyxPaths] as the mark has them. */
internal fun DrawScope.drawCalyx(calyx: Path, stem: Path) {
    drawPath(calyx, MarkPalette.Calyx)
    drawPath(calyx, MarkPalette.Ink, style = Stroke(CALYX_OUTLINE_WIDTH, join = StrokeJoin.Round))
    drawPath(stem, MarkPalette.Stem, style = Stroke(STEM_WIDTH, cap = StrokeCap.Round))
}

private fun toPath(data: String): Path = PathParser().parsePathString(data).toPath()

@Preview(showBackground = true)
@Composable
private fun HeirloomMarkPreview() {
    GardenTheme { HeirloomMark() }
}
