package com.gardeningapp.ui.bed

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.MotionDurationScale
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.components.rememberIsReducedMotion
import java.time.LocalDate
import kotlinx.coroutines.withContext

private const val PLANT_MILLIS = 300
private const val CLEAR_MILLIS = 450
private const val FADE_MILLIS = 150

/** Runs an animation at its own speed even though the system has animations turned off. */
private object FullSpeed : MotionDurationScale {
    override val scaleFactor = 1f
}

/**
 * The plant and clear animations under way in the close-up. [plantProgress] and [clearProgress] run from 0 to 1, and
 * are read while drawing. With reduced motion, both are a quick fade instead of movement.
 */
internal class PlantingMotion(
    val changes: PlantingChanges,
    val isReduced: Boolean,
    private val plant: Animatable<Float, *>,
    private val clear: Animatable<Float, *>,
) {
    fun plantProgress(): Float = plant.value

    fun clearProgress(): Float = clear.value
}

/** Watches [plantings] for crops going in and coming out, and animates each. Nothing animates before [isLoaded]. */
@Composable
internal fun rememberPlantingMotion(plantings: List<Planting>, isLoaded: Boolean, today: LocalDate): PlantingMotion {
    val isReduced = rememberIsReducedMotion()
    val last = remember { LastPlantings() }
    // Worked out during composition, so a newly planted crop is never drawn whole for a frame first.
    val changes = remember(plantings, isLoaded) {
        val before = last.plantings
        last.plantings = plantings.takeIf { isLoaded }
        if (before == null || !isLoaded) PlantingChanges() else changesBetween(before, plantings, today)
    }
    val plant = remember(changes.planted) { Animatable(0f) }
    val clear = remember(changes.cleared) { Animatable(0f) }
    LaunchedEffect(plant) {
        if (changes.planted != null) plant.play(PLANT_MILLIS, isReduced)
    }
    LaunchedEffect(clear) {
        if (changes.cleared != null) clear.play(CLEAR_MILLIS, isReduced)
    }
    return PlantingMotion(changes, isReduced, plant, clear)
}

private class LastPlantings(var plantings: List<Planting>? = null)

private suspend fun Animatable<Float, *>.play(millis: Int, isReduced: Boolean) {
    if (isReduced) {
        withContext(FullSpeed) { animateTo(1f, tween(FADE_MILLIS, easing = LinearEasing)) }
    } else {
        animateTo(1f, tween(millis, easing = FastOutSlowInEasing))
    }
}
