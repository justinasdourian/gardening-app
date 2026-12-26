package com.gardeningapp.notifications

import com.gardeningapp.AppContainer
import com.gardeningapp.ResourceTest
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.ReminderDraft
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.openGardenDatabase
import com.gardeningapp.data.plusDays
import com.gardeningapp.temporaryFolder
import com.gardeningapp.testContainer
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.atTime

class IosReminderNotificationsTest : ResourceTest() {
    private val folder = temporaryFolder()
    private val phone = FakePhoneNotifications()
    private val kept = FakeKeptTaps()

    // The repositories check dates against the real day, so the tests use it too.
    private val today = currentDate()
    private var time = today.atTime(8, 0)

    private val opened = mutableListOf<TestApp>()

    /** The app as a new process has it: nothing is kept but the files and the notification center. */
    private inner class TestApp {
        private val database = openGardenDatabase(folder)
        private val files = testContainer(folder, database)
        val container: AppContainer = files.container
        val notifications = IosReminderNotifications(phone, kept, { container }, { time }, { {} })

        suspend fun close() {
            files.close()
            database.close()
        }
    }

    private suspend fun launch(): TestApp {
        opened.lastOrNull()?.close()
        return TestApp().also { opened += it }
    }

    @AfterTest
    fun closeApp() = runBlocking {
        opened.lastOrNull()?.close()
        Unit
    }

    /** A carrot whose Thin falls on [thinOn]. */
    private suspend fun TestApp.carrot(thinOn: kotlinx.datetime.LocalDate = today, row: Int = 0): Long {
        val garden = container.repository
        val bedId = garden.observeYard().first().firstOrNull()?.id
            ?: garden.addBed("Bed 2", 8, 4, BedPlacement(0, 0))
        return garden.plant(
            bedId,
            BedArea.foot(row, 0),
            "Carrot",
            variety = "Nantes",
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = thinOn.minusDays(21),
            seedPacketId = null,
            today = today,
        )
    }

    private suspend fun TestApp.thin(plantingId: Long) = container.reminders.observeReminders().first()
        .first { it.plantingId == plantingId && it.type == ReminderType.Thin }

    private fun thins() = phone.scheduled.values.filter { it.category == ReminderCategory.Task }

    private suspend fun IosReminderNotifications.tap(button: Tap.Button, tapped: IosNotification) {
        keep(button, tapped)
        answerKept()
    }

    @Test
    fun `changing one reminder leaves the others scheduled as they were`() = runBlocking {
        val app = launch()
        val first = app.carrot(today.plusDays(1))
        app.carrot(today.plusDays(2), row = 1)
        app.notifications.sync()
        val moved = app.thin(first)
        phone.changes.clear()

        app.container.reminders.update(moved.id, ReminderDraft(today.plusDays(3)))
        app.notifications.sync()

        val old = IosNotification.reminderId(moved.id, today.plusDays(1))
        val new = IosNotification.reminderId(moved.id, today.plusDays(3))
        assertEquals(listOf("cancel $old", "add $new"), phone.changes)
    }

    @Test
    fun `a missing one is added again`() = runBlocking {
        val app = launch()
        app.carrot(today.plusDays(1))
        app.notifications.sync()
        val id = thins().single().id
        phone.scheduled.remove(id)

        app.notifications.sync()

        assertEquals(id, thins().single().id)
    }

    @Test
    fun `nothing is scheduled until she allows it`() = runBlocking {
        phone.access = NotificationAccess.NotAsked
        val app = launch()
        app.carrot(today.plusDays(1))

        app.notifications.sync()

        assertEquals(emptyList(), thins())
        assertEquals(today.plusDays(1), app.container.notificationStore.armedAt()?.date)
    }

    /** A carrot's Thin, shown at ten with the app closed. */
    private suspend fun shownThin(): IosNotification {
        val app = launch()
        app.carrot()
        app.notifications.sync()
        val id = thins().single().id
        phone.show(id)
        time = today.atTime(10, 5)
        return requireNotNull(phone.showing[id])
    }

    @Test
    fun `Mark done then Undo work after the app has closed`() = runBlocking {
        val tapped = shownThin()

        val marking = launch()
        marking.notifications.tap(Tap.Button.Done, tapped)

        val result = phone.showing.values.single()
        assertEquals("Marked done.", result.body)
        assertEquals(today, marking.thin(tapped.plantingId).lastDoneDate)

        val undoing = launch()
        undoing.notifications.tap(Tap.Button.Undo, result)

        assertNull(undoing.thin(tapped.plantingId).lastDoneDate)
        val back = phone.showing.values.single()
        assertEquals(tapped.id, back.id)
        assertTrue(back.isQuiet)
    }

    @Test
    fun `Mark done twice leaves one result`() = runBlocking {
        val tapped = shownThin()
        val app = launch()

        app.notifications.tap(Tap.Button.Done, tapped)
        app.notifications.tap(Tap.Button.Done, tapped)

        assertEquals(listOf(IosNotification.resultId(tapped.reminderId)), phone.showing.keys.toList())
        assertEquals(today, app.thin(tapped.plantingId).lastDoneDate)
    }

    @Test
    fun `Mark done on a planting since cleared only takes it down`() = runBlocking {
        val tapped = shownThin()
        val app = launch()
        app.container.repository.clearSquare(tapped.plantingId, today, notes = null)

        app.notifications.tap(Tap.Button.Done, tapped)

        assertEquals(emptyMap(), phone.showing)
    }

    @Test
    fun `results come down when the app comes to the front`() = runBlocking {
        val tapped = shownThin()
        val app = launch()
        app.notifications.tap(Tap.Button.Done, tapped)

        app.notifications.onFront()

        assertEquals(emptyMap(), phone.showing)
    }

    @Test
    fun `a tap the app was stopped before answering is done when it is next opened`() = runBlocking {
        val tapped = shownThin()
        launch().notifications.keep(Tap.Button.Done, tapped)

        val app = launch()
        app.notifications.onFront()

        assertEquals(today, app.thin(tapped.plantingId).lastDoneDate)
        assertEquals(listOf(IosNotification.resultId(tapped.reminderId)), phone.showing.keys.toList())
        assertEquals(emptyList(), kept.all())
    }

    @Test
    fun `a database that won't open says it couldn't save`() = runBlocking {
        val tapped = shownThin()
        val broken = IosReminderNotifications(phone, kept, { error("No database") }, { time }, { {} })

        broken.tap(Tap.Button.Done, tapped)

        val result = phone.showing.getValue(IosNotification.resultId(tapped.reminderId))
        assertEquals("Couldn’t save your change. Try again.", result.body)
        assertEquals(tapped.title, result.title)
    }

    @Test
    fun `with 61 due 60 are planned and the list read back matches`() = runBlocking {
        val app = launch()
        val plantingId = app.carrot(today.plusDays(1))
        val thin = app.thin(plantingId)
        app.container.reminders.update(thin.id, ReminderDraft(today.plusDays(1), everyDays = 1))

        app.notifications.sync()
        phone.changes.clear()
        app.notifications.sync()

        assertEquals(NotificationPlan.MAX_AHEAD, phone.scheduled.size)
        assertEquals(emptyList(), phone.changes)
    }
}
