package com.gardeningapp.ui.yard

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/** The map's view state for each garden, so switching back finds it as she left it. */
class GardenViewports(private val byGarden: MutableMap<Long, YardViewport> = mutableMapOf()) {
    fun of(gardenId: Long?): YardViewport = byGarden.getOrPut(gardenId ?: NO_GARDEN) { YardViewport() }

    companion object {
        /** Before the first garden exists, which the first one then takes over. */
        private const val NO_GARDEN = 0L

        val Saver: Saver<GardenViewports, Any> = listSaver(
            save = { viewports ->
                viewports.byGarden.map { (id, viewport) ->
                    listOf(id, with(YardViewport.Saver) { save(viewport) })
                }
            },
            restore = { saved ->
                val entries = saved.map { entry ->
                    val (id, viewport) = entry
                    id as Long to requireNotNull(YardViewport.Saver.restore(requireNotNull(viewport)))
                }
                GardenViewports(entries.toMap().toMutableMap())
            },
        )
    }
}
