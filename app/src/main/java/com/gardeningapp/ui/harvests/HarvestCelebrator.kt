package com.gardeningapp.ui.harvests

import android.database.sqlite.SQLiteException
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.HarvestRepository
import com.gardeningapp.data.Planting
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Holds the animation to play on one screen, loading it once a harvest has been saved. */
class HarvestCelebrator(
    private val repository: HarvestRepository,
    private val settings: AnimationSettings,
    private val scope: CoroutineScope,
) {
    private val playing = MutableStateFlow<HarvestAnimation?>(null)
    private var loading: Job? = null
    private var lastId = 0L

    val animation: StateFlow<HarvestAnimation?> = playing

    /**
     * Loads what to play for a harvest of [planting] just saved. The harvest is safe by now, so a failure plays
     * nothing and says nothing: the message already says it was logged.
     */
    fun celebrate(planting: Planting) {
        end()
        loading = scope.launch {
            try {
                if (!settings.isHarvestBasketOn.first()) return@launch
                val celebration = repository.latestCelebration(settings.harvestSeed()) ?: return@launch
                playing.value = HarvestAnimation(++lastId, celebration, planting.bedId, planting.area)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                playing.value = null
            } catch (e: SQLiteException) {
                playing.value = null
            } catch (e: IllegalStateException) {
                playing.value = null
            } catch (e: IllegalArgumentException) {
                playing.value = null
            }
        }
    }

    /** Ends the animation [id], if it is still the one showing. */
    fun finish(id: Long) {
        playing.update { it?.takeIf { shown -> shown.id != id } }
    }

    /** Ends whatever is showing or on its way, as Undo does. */
    fun end() {
        loading?.cancel()
        playing.value = null
    }
}
