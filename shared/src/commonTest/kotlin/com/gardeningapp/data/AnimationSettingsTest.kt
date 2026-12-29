package com.gardeningapp.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class AnimationSettingsTest {
    private val settings = AnimationSettings(InMemoryPreferences())

    @Test
    fun `the harvest basket is on until she turns it off`() = runTest {
        val atFirst = settings.isHarvestBasketOn.first()

        settings.setHarvestBasketOn(false)

        assertTrue(atFirst)
        assertFalse(settings.isHarvestBasketOn.first())
    }

    @Test
    fun `the seed is picked once and then stays`() = runTest {
        val first = async { settings.harvestSeed() }
        val second = async { settings.harvestSeed() }

        assertEquals(first.await(), second.await())
        assertEquals(first.await(), settings.harvestSeed())
    }
}
