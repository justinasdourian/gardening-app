package com.gardeningapp.data

/** How many characters [text] counts as toward the notes limit. An emoji is one, not two. */
fun notesLength(text: String): Int = text.codePointCount(0, text.length)

/** [text] cut to [GardenRepository.MAX_NOTES_LENGTH] characters, never splitting a surrogate pair. */
fun limitNotes(text: String): String {
    if (notesLength(text) <= GardenRepository.MAX_NOTES_LENGTH) return text
    return text.substring(0, text.offsetByCodePoints(0, GardenRepository.MAX_NOTES_LENGTH))
}

/** Trailing whitespace trimmed, blank as null, line breaks kept. */
internal fun cleanNotes(raw: String?): String? {
    val notes = raw?.trimEnd()?.takeIf { it.isNotBlank() } ?: return null
    require(notesLength(notes) <= GardenRepository.MAX_NOTES_LENGTH) {
        "Notes can't be longer than ${GardenRepository.MAX_NOTES_LENGTH} characters"
    }
    return notes
}
