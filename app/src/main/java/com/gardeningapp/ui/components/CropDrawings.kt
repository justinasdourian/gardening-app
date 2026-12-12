package com.gardeningapp.ui.components

import androidx.compose.ui.graphics.Color
import com.gardeningapp.ui.theme.CropPalette

// The 16 drawn crops, ported by hand from docs/shipped/restyle/design/CropIcon.dc.html in its drawing order.
// Circles and ellipses are written as paths. Widths are in crop grid units.

internal val cropDrawings: List<CropArt> by lazy {
    listOf(
        tomato(),
        pepper(),
        carrot(),
        radish(),
        beet(),
        onion(),
        garlic(),
        lettuce(),
        kale(),
        basil(),
        bean(),
        pea(),
        zucchini(),
        cucumber(),
        strawberry(),
        corn(),
    )
}

private fun tomato() = CropArt(
    "Tomato",
    CropPalette.TomatoWash,
    listOf(
        shape(CropPalette.Red, 2f, "M10 28a14 14 0 1 0 28 0a14 14 0 1 0 -28 0z"),
        shape(CropPalette.Stem, 1.6f, "M24 13l3 5 6-1-4 4 1 5-6-3-6 3 1-5-4-4 6 1z"),
        highlight(2.4f, CropPalette.Highlight, "M15 27c1-4 3-6 6-7"),
    ),
)

private fun pepper() = CropArt(
    "Pepper",
    CropPalette.PepperWash,
    listOf(
        shape(
            CropPalette.Gold,
            2f,
            "M13 21c0-5 5-7 11-7s11 2 11 7c0 8-2 18-7 20-2 1-3-1-4-1s-2 2-4 1c-5-2-7-12-7-20z",
        ),
        line(3f, CropPalette.Stem, "M24 14V9c0-2 2-4 5-4"),
        detail(1.4f, "M24 20v18"),
    ),
)

private fun carrot() = CropArt(
    "Carrot",
    CropPalette.CarrotWash,
    listOf(
        line(2.6f, CropPalette.Stem, "M24 15c-1-5-4-8-8-9M24 15c0-5 1-9 3-11M24 15c2-4 5-7 9-7"),
        shape(CropPalette.Orange, 2f, "M15 16c3-2 15-2 18 0 1 6-5 22-9 27-4-5-10-21-9-27z"),
        detail(1.4f, "M18 22h5M21 29h5M22 35h3"),
    ),
)

private fun radish() = CropArt(
    "Radish",
    CropPalette.RadishWash,
    listOf(
        shape(CropPalette.Leaf, 1.6f, "M24 18c-2-6-7-10-12-10 1 6 6 10 12 10zM24 18c2-6 7-10 12-10-1 6-6 10-12 10z"),
        shape(CropPalette.Pink, 2f, "M24 18c8 0 12 5 12 11 0 7-6 11-12 11s-12-4-12-11c0-6 4-11 12-11z"),
        line(1.6f, CropPalette.Line, "M24 40v6"),
    ),
)

private fun beet() = CropArt(
    "Beet",
    CropPalette.BeetWash,
    listOf(
        shape(CropPalette.DarkLeaf, 1.6f, "M22 18c-3-6-8-9-13-9 1 6 7 9 13 9zM26 18c3-6 8-9 13-9-1 6-7 9-13 9z"),
        shape(CropPalette.Plum, 2f, "M24 18c8 0 13 6 12 13-1 6-7 9-12 14-5-5-11-8-12-14-1-7 4-13 12-13z"),
        highlight(2f, CropPalette.PinkLight, "M18 27c1-3 3-5 6-5"),
    ),
)

private fun onion() = CropArt(
    "Onion",
    CropPalette.OnionWash,
    listOf(
        shape(CropPalette.Gold, 2f, "M24 7c2 6 12 12 12 22 0 7-5 12-12 12s-12-5-12-12c0-10 10-16 12-22z"),
        line(1.4f, CropPalette.Line, "M20 41l-1 4M24 41v4M28 41l1 4"),
        detail(1.4f, "M24 14c-4 6-6 12-6 18M24 14c4 6 6 12 6 18"),
    ),
)

private fun garlic() = CropArt(
    "Garlic",
    CropPalette.GarlicWash,
    listOf(
        shape(CropPalette.Ivory, 2f, "M24 7c3 6 13 10 13 21 0 8-6 13-13 13s-13-5-13-13c0-11 10-15 13-21z"),
        detail(1.3f, "M24 16c-6 6-6 18 0 25M24 16c6 6 6 18 0 25M17 24c-2 6-1 12 3 16M31 24c2 6 1 12-3 16"),
    ),
)

private fun lettuce() = CropArt(
    "Lettuce",
    CropPalette.LettuceWash,
    listOf(
        shape(
            CropPalette.PaleLeaf,
            2f,
            "M24 9c5 0 7 3 8 5 4 0 8 4 7 9 3 3 2 9-2 11-1 4-6 6-9 4-2 2-6 2-8 0-3 2-8 0-9-4 " +
                "-4-2-5-8-2-11-1-5 3-9 7-9 1-2 3-5 8-5z",
        ),
        detail(1.4f, "M24 38V20M24 27l-6-6M24 27l6-6M24 33l-8-4M24 33l8-4"),
    ),
)

private fun kale() = CropArt(
    "Kale",
    CropPalette.KaleWash,
    listOf(
        shape(
            CropPalette.DarkLeaf,
            2f,
            "M24 30c-9 0-14-8-13-18 3 1 4-2 7-1 1-3 4-4 6-3 2-1 5 0 6 3 3-1 4 2 7 1 1 10-4 18-13 18z",
        ),
        line(1.6f, CropPalette.Line, "M24 44V30"),
        detail(1.6f, "M24 30V12M24 22l-5-4M24 22l5-4"),
    ),
)

private fun basil() = CropArt(
    "Basil",
    CropPalette.BasilWash,
    listOf(
        line(2f, CropPalette.Line, "M24 42V14"),
        shape(
            CropPalette.Leaf,
            1.8f,
            "M24 25c-10 2-14-4-14-10 8-1 14 2 14 10zM24 32c10 2 14-4 14-10-8-1-14 2-14 10z " +
                "M24 15c-3-3-3-6 0-9 3 3 3 6 0 9z",
        ),
    ),
)

private fun bean() = CropArt(
    "Bean",
    CropPalette.BeanWash,
    listOf(
        shape(CropPalette.Pod, 2f, "M12 9c4 0 6 6 9 14s8 13 15 14c-2 4-9 5-15 0S10 18 9 12c0-2 1-3 3-3z"),
        line(1.6f, CropPalette.Line, "M12 9c-1-2 0-4 2-5"),
        detail(1.6f, "M15 17l2 1M19 25l2 1M24 32l2 1"),
    ),
)

private fun pea() = CropArt(
    "Pea",
    CropPalette.PeaWash,
    listOf(
        shape(CropPalette.PaleLeaf, 2f, "M7 31c6-11 20-17 33-15-2 11-14 21-29 19-3 0-5-2-4-4z"),
        shape(CropPalette.Stem, 1.4f, "M12.4 29a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0z"),
        shape(CropPalette.Stem, 1.4f, "M19.9 25.5a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0z"),
        shape(CropPalette.Stem, 1.4f, "M27.4 21.5a3.6 3.6 0 1 0 7.2 0a3.6 3.6 0 1 0 -7.2 0z"),
    ),
)

private fun zucchini() = CropArt(
    "Zucchini",
    CropPalette.ZucchiniWash,
    listOf(
        shape(CropPalette.DarkLeaf, 2f, "M10 37c-3-3-2-6 1-9L30 10c3-3 7-3 9 0s1 6-1 8L19 37c-3 3-7 3-9 0z"),
        line(3f, CropPalette.Stem, "M37 11l4-5"),
        highlight(1.8f, CropPalette.Sheen, "M16 30l14-14"),
    ),
)

private fun cucumber() = CropArt(
    "Cucumber",
    CropPalette.CucumberWash,
    listOf(
        shape(CropPalette.Pod, 2f, "M10.07 34.75A17 8 -35 1 0 37.93 15.25A17 8 -35 1 0 10.07 34.75z"),
        detail(2.4f, "M15 29h.1M20 24h.1M25 21h.1M30 18h.1M19 31h.1M24 28h.1M29 24h.1"),
    ),
)

private fun strawberry() = CropArt(
    "Strawberry",
    CropPalette.StrawberryWash,
    listOf(
        shape(
            CropPalette.Red,
            2f,
            "M24 42c-8-4-13-12-13-20 0-5 4-7 7-7 3 0 4 1 6 1s3-1 6-1c3 0 7 2 7 7 0 8-5 16-13 20z",
        ),
        shape(CropPalette.Stem, 1.6f, "M16 16l8-7 8 7-8-2z"),
        highlight(2.4f, CropPalette.Highlight, "M18 23h.1M24 22h.1M30 23h.1M21 29h.1M27 29h.1M24 35h.1"),
    ),
)

private fun corn() = CropArt(
    "Corn",
    CropPalette.CornWash,
    listOf(
        shape(CropPalette.Yellow, 2f, "M24 6c6 4 8 14 8 22s-3 14-8 14-8-6-8-14 2-18 8-22z"),
        shape(
            CropPalette.Leaf,
            1.8f,
            "M24 42c-8-2-14-10-14-20 4 4 8 8 10 14M24 42c8-2 14-10 14-20-4 4-8 8-10 14",
        ),
        detail(1.2f, "M24 10v28M19 18h10M18 25h12M19 32h10"),
    ),
)

private fun shape(fill: Color, width: Float, path: String) =
    CropLayer(path, fill, CropPalette.Line, width, CropLayerRole.Body)

private fun line(width: Float, color: Color, path: String) = CropLayer(path, null, color, width, CropLayerRole.Body)

private fun detail(width: Float, path: String) = CropLayer(path, null, CropPalette.Line, width, CropLayerRole.Detail)

private fun highlight(width: Float, color: Color, path: String) =
    CropLayer(path, null, color, width, CropLayerRole.Highlight)
