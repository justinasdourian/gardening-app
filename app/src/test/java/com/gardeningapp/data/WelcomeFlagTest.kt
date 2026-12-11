package com.gardeningapp.data

import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WelcomeFlagTest : DatabaseTestBase() {
    @Test
    fun `a fresh install hasn't seen the welcome`() = runTest {
        assertFalse(GardenRepository(db, preferences).hasSeenWelcome.first())
    }

    @Test
    fun `marking the welcome seen sticks`() = runTest {
        val repo = GardenRepository(db, preferences)

        repo.markWelcomeSeen()

        assertTrue(repo.hasSeenWelcome.first())
    }

    @Test
    fun `the flag survives a new repository instance`() = runTest {
        GardenRepository(db, preferences).markWelcomeSeen()

        assertTrue(GardenRepository(db, preferences).hasSeenWelcome.first())
    }
}
