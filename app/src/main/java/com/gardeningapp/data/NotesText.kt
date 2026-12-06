package com.gardeningapp.data

/** How many characters [text] counts as toward the notes limit. An emoji is one, not two. */
fun notesLength(text: String): Int = text.codePointCount(0, text.length)

/** [text] cut to [GardenRepository.MAX_NOTES_LENGTH] characters, never splitting a surrogate pair. */
fun limitNotes(text: String): String {
    if (notesLength(text) <= GardenRepository.MAX_NOTES_LENGTH) return text
    return text.substring(0, text.offsetByCodePoints(0, GardenRepository.MAX_NOTES_LENGTH))
}
