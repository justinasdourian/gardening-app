package com.gardeningapp.ui.notes

import com.gardeningapp.data.GardenRepository

/** [text] cut to the notes limit, counting Unicode code points so an emoji is one character. */
fun limitNotes(text: String): String {
    if (text.codePointCount(0, text.length) <= GardenRepository.MAX_NOTES_LENGTH) return text
    return text.substring(0, text.offsetByCodePoints(0, GardenRepository.MAX_NOTES_LENGTH))
}

/** How many characters [text] counts as toward the notes limit. */
fun notesLength(text: String): Int = text.codePointCount(0, text.length)
