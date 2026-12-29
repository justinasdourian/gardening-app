package com.gardeningapp.data

/** [text] in Unicode's NFD form, with each accent as its own character after the letter. */
internal expect fun decomposed(text: String): String
