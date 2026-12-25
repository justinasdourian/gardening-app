package com.gardeningapp.ui.components

import com.gardeningapp.shared.resources.Res
import kotlinx.coroutines.runBlocking

private const val FILE = "files/crop-drawings.json"

/** The app's set of crop drawings, and which of them a planting or packet shows. */
class CropDrawings(val all: List<CropArt>) {
    private val matcher = CropMatcher(all)
    private val lock = Lock()

    // Holds a CropArt or NONE, to tell a crop with no drawing from one not looked up yet.
    private val found = mutableMapOf<Pair<String, String>, Any>()

    /**
     * The drawing for a crop the user named, or null for one that gets a letter seal. A null [variety] gives the
     * plain crop, unless the crop's own name says more ("Cherry tomato").
     */
    fun find(cropName: String, variety: String?): CropArt? = lock.withLock {
        found.getOrPut(cropName to variety.orEmpty()) { matcher.match(cropName, variety.orEmpty()) ?: NONE } as? CropArt
    }

    companion object {
        private val NONE = Any()

        private val shared by lazy {
            val json = runBlocking { Res.readBytes(FILE) }.decodeToString()
            CropDrawings(readCropDrawings(json))
        }

        /**
         * The drawings, read from the shared resources the first time and kept. A caller that arrives while another
         * thread is reading them waits for that read.
         */
        fun get(): CropDrawings = shared
    }
}
