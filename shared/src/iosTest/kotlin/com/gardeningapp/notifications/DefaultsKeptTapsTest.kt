package com.gardeningapp.notifications

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import platform.Foundation.NSUserDefaults

private const val SUITE = "keptTapsTest"

class DefaultsKeptTapsTest {
    private val defaults = NSUserDefaults(suiteName = SUITE)
    private val day = LocalDate(2026, 4, 1)

    @AfterTest
    fun clear() = defaults.removePersistentDomainForName(SUITE)

    private fun tap(button: Tap.Button, reminderId: Long, undo: String? = null) = Tap(
        button = button,
        notification = IosNotification(
            id = IosNotification.reminderId(reminderId, day),
            title = "Carrot in Bed 2",
            body = "Time to thin.",
            category = null,
            thread = null,
            reminderId = reminderId,
            plantingId = 7,
            due = day,
            undo = undo,
        ),
        at = day.atTime(10, 5),
    )

    @Test
    fun `a tap is read back as it was until it is removed`() {
        val first = tap(Tap.Button.Done, reminderId = 1)
        val second = tap(Tap.Button.Undo, reminderId = 2, undo = "{}")

        DefaultsKeptTaps(defaults).add(first)
        DefaultsKeptTaps(defaults).add(second)
        val read = DefaultsKeptTaps(defaults).all()
        DefaultsKeptTaps(defaults).remove(first)

        assertEquals(listOf(first, second), read)
        assertEquals(listOf(second), DefaultsKeptTaps(defaults).all())
    }
}
