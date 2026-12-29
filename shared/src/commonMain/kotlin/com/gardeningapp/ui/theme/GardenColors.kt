package com.gardeningapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Colors the design needs beyond Material's color scheme. */
@Immutable
data class GardenColors(
    val bedFrame: Color,
    /** The hard shadow under a bed's frame. */
    val bedLip: Color,
    /** The brand red where it isn't an error: the Garden header and the empty-state tomato. */
    val roma: Color,
    val greenZebra: Color,
    val growingTag: Color,
    val onGrowingTag: Color,
    val calyx: Color,
    /** The icon and label of a button that marks something done, dark enough to read as text on white. */
    val done: Color,
    val noticeIcon: Color,
    val soil: Color,
    val selectedSquare: Color,
    val mapBackground: Color,
    /** A card that sits quietly on a white sheet, such as the notes card. */
    val quietPanel: Color,
    /** The dots of the yard map's one-foot grid. */
    val mapDot: Color,
    /** The yard map's background and dots while a bed is being edited, tinted so the mode reads at a glance. */
    val editMapBackground: Color,
    val editMapDot: Color,
    val editHeader: Color,
    /** A notice laid over the map, such as the one counting squares left to clear. */
    val noticeContainer: Color,
    val noticeContent: Color,
    /** The example text in an empty field, light enough not to pass for something typed. */
    val placeholder: Color,
    /** The scanning camera's black surround, and the text on it. */
    val cameraBackground: Color,
    val onCamera: Color,
    val onCameraVariant: Color,
)
