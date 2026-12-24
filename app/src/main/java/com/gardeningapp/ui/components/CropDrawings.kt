package com.gardeningapp.ui.components

import android.content.Context
import java.util.concurrent.ConcurrentHashMap

private const val ASSET = "crop-drawings.json"

/** The app's set of crop drawings, and which of them a planting or packet shows. */
class CropDrawings(val all: List<CropArt>) {
    private val matcher = CropMatcher(all)

    // Holds a CropArt or NONE, as the map can't hold null.
    private val found = ConcurrentHashMap<Pair<String, String>, Any>()

    /**
     * The drawing for a crop the user named, or null for one that gets a letter seal. A null [variety] gives the
     * plain crop, unless the crop's own name says more ("Cherry tomato").
     */
    fun find(cropName: String, variety: String?): CropArt? =
        found.getOrPut(cropName to variety.orEmpty()) { matcher.match(cropName, variety.orEmpty()) ?: NONE } as? CropArt

    companion object {
        private val NONE = Any()

        @Volatile
        private var loaded: CropDrawings? = null

        /**
         * The drawings, read from the app's assets the first time and kept. A caller that arrives while another
         * thread is reading them waits for that read.
         */
        fun get(context: Context): CropDrawings = loaded ?: synchronized(this) {
            loaded ?: CropDrawings(context.applicationContext.assets.open(ASSET).use(::readCropDrawings))
                .also { loaded = it }
        }
    }
}
