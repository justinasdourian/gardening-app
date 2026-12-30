package com.gardeningapp.data.online

/** Thrown when something saved online holds more than this version can keep. The app asks her to update. */
class NewerFormatException(cause: Throwable? = null) :
    IllegalStateException("Saved by a newer version of Heirloom", cause)
