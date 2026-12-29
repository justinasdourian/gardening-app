package com.gardeningapp.notifications

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.ReminderDraft
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import com.gardeningapp.data.plusWeeks
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toKotlinLocalDateTime
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Notifications with the app closed: a fake clock, the real database and the shadows of Android's services. */
@RunWith(RobolectricTestRunner::class)
class ReminderNotificationsTest : DatabaseTestBase() {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val alarms = shadowOf(context.getSystemService(Context.ALARM_SERVICE) as AlarmManager)

    private var today = LocalDate(2026, 7, 6)
    private var zone = ZoneId.of("America/New_York")
    private var time = today.atTime(8, 0)

    private val store = NotificationStore(InMemoryPreferences(), InMemoryPreferences())
    private lateinit var garden: GardenRepository
    private lateinit var reminders: ReminderRepository
    private var bedId = 0L

    @Before
    fun createRepositories() = runTest {
        garden = GardenRepository(db, preferences)
        reminders = ReminderRepository(db)
        bedId = garden.addBed("Bed 2", 8, 4, BedPlacement(0, 0))
    }

    private var isSteppedAside = false

    private fun notifications() = ReminderNotifications(context, garden, reminders, store, { isSteppedAside }) {
        ZonedDateTime.of(time.toJavaLocalDateTime(), zone)
    }

    /** A carrot whose Thin falls on [thinOn]. */
    private suspend fun carrot(thinOn: LocalDate = today, row: Int = 0): Long = garden.plant(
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

    private suspend fun thin(plantingId: Long) = reminders.observeReminders().first()
        .first { it.plantingId == plantingId && it.type == ReminderType.Thin }

    private fun showing(): List<Notification> = shadowOf(manager).allNotifications

    private fun text(notification: Notification) = notification.extras.getCharSequence(Notification.EXTRA_TEXT)

    private fun title(notification: Notification) = notification.extras.getCharSequence(Notification.EXTRA_TITLE)

    private fun alarmAt(): LocalDateTime? = alarms.scheduledAlarms.singleOrNull()
        ?.let { java.time.Instant.ofEpochMilli(it.triggerAtMs).atZone(zone).toLocalDateTime().toKotlinLocalDateTime() }

    private suspend fun ringAtTen(service: ReminderNotifications = notifications()) {
        time = today.atTime(10, 5)
        service.run()
    }

    @Test
    fun `after the move nothing rings, shows or changes`() = runTest {
        carrot()
        val notifications = notifications()
        notifications.run()
        val reminder = reminders.observeReminders().first().first { it.type == ReminderType.Thin }

        isSteppedAside = true
        notifications.markDone(reminder.id, today)
        notifications.run()

        assertEquals(0, manager.activeNotifications.size)
        assertNull(alarms.peekNextScheduledAlarm())
        assertNull(reminders.observeReminders().first().first { it.id == reminder.id }.lastDoneDate)
    }

    @Test
    fun `the alarm is set for ten and posts the reminder once`() = runTest {
        carrot()
        val service = notifications()
        service.sync()
        assertEquals(today.atTime(10, 0), alarmAt())

        ringAtTen(service)
        service.run()

        val posted = showing().single()
        assertEquals("Nantes Carrot in Bed 2", title(posted))
        assertEquals("May be ready to thin.", text(posted))
        assertEquals(listOf("Mark done", "Remind me later"), posted.actions.map { it.title.toString() })
    }

    @Test
    fun `two of one action on one day get a summary`() = runTest {
        carrot()
        carrot(row = 1)

        ringAtTen()

        assertEquals(3, showing().size)
        val summary = showing().single { it.flags and Notification.FLAG_GROUP_SUMMARY != 0 }
        assertEquals("Thin 2 plantings", title(summary))
        assertEquals("Thin 2 plantings", summary.extras.getCharSequence(Notification.EXTRA_SUB_TEXT))
    }

    @Test
    fun `taps lead to the planting, and Remind me later to its calendar`() = runTest {
        val id = carrot()
        ringAtTen()

        val posted = showing().single()
        val later = shadowOf(posted.actions[1].actionIntent).savedIntent

        assertEquals(PlantingLink(id), shadowOf(posted.contentIntent).savedIntent.plantingLink())
        assertEquals(PlantingLink(id, thin(id).id), later.plantingLink())
    }

    @Test
    fun `Mark done records the day without opening the app, and Undo takes it back`() = runTest {
        val id = carrot()
        ringAtTen()
        val done = showing().single().actions[0].actionIntent
        val reminderId = shadowOf(done).savedIntent.getLongExtra(ReminderActionReceiver.EXTRA_REMINDER_ID, 0)

        notifications().markDone(reminderId, today)

        assertEquals(today, thin(id).lastDoneDate)
        val result = showing().single()
        assertEquals("Marked done.", text(result))
        val extras: Bundle = shadowOf(result.actions.single().actionIntent).savedIntent
            .getBundleExtra(ReminderActionReceiver.EXTRA_UNDO)!!

        notifications().undo(reminderId, extras)

        assertNull(thin(id).lastDoneDate)
        assertEquals("May be ready to thin.", text(showing().single()))
    }

    @Test
    fun `Mark done on an answered reminder only takes the notification down`() = runTest {
        val id = carrot()
        ringAtTen()
        val reminder = thin(id)
        reminders.markDone(listOf(reminder.id), today, today)

        notifications().markDone(reminder.id, today)

        assertEquals(emptyList(), showing())
    }

    /** A carrot with its Thin replaced by her own reminder, due today and repeating every [everyDays] days. */
    private suspend fun repeating(everyDays: Int): Long {
        val id = carrot(thinOn = today.plusDays(20))
        reminders.add(id, ReminderType.Custom, ReminderDraft(today, everyDays = everyDays, title = "Water"))
        return reminders.observeReminders().first().first { it.plantingId == id && it.type == ReminderType.Custom }.id
    }

    private suspend fun lastDone(reminderId: Long) =
        reminders.observeReminders().first().first { it.id == reminderId }.lastDoneDate

    @Test
    fun `Mark done tapped twice on a repeat keeps an Undo that works`() = runTest {
        val id = repeating(everyDays = 14)
        ringAtTen()

        notifications().markDone(id, today)
        notifications().markDone(id, today)

        val result = showing().single()
        val extras = shadowOf(result.actions.single().actionIntent).savedIntent
            .getBundleExtra(ReminderActionReceiver.EXTRA_UNDO)!!
        notifications().undo(id, extras)
        assertNull(lastDone(id))
    }

    @Test
    fun `Mark done works the morning after a daily reminder posted`() = runTest {
        val id = repeating(everyDays = 1)
        ringAtTen()
        val posted = today
        today = today.plusDays(1)
        time = today.atTime(8, 0)

        notifications().markDone(id, posted)

        assertEquals(today, lastDone(id))
    }

    @Test
    fun `the Mark done button carries the date it spoke of`() = runTest {
        carrot()

        ringAtTen()

        val intent = shadowOf(showing().single().actions[0].actionIntent).savedIntent
        assertEquals(today.toString(), intent.getStringExtra(ReminderActionReceiver.EXTRA_DUE))
    }

    @Test
    @Config(shadows = [RecordingNotificationManager::class])
    fun `a repeat still showing is taken down before its next round posts, so it alerts again`() = runTest {
        val id = repeating(everyDays = 7)
        ringAtTen()
        RecordingNotificationManager.calls.clear()
        today = today.plusDays(7)

        ringAtTen()

        val mine = RecordingNotificationManager.calls.filter { it.endsWith(" reminder $id") }
        assertEquals(listOf("cancel reminder $id", "notify reminder $id"), mine)
    }

    @Test
    fun `a date that passed during a quiet week never notifies`() = runTest {
        notifications().sync()
        today = today.plusDays(7)
        time = today.atTime(8, 0)
        notifications().sync()

        carrot(thinOn = today.minusDays(2))
        notifications().sync()

        assertNull(alarmAt())
    }

    @Test
    fun `a phone off for two days still catches up after being opened twice`() = runTest {
        carrot(thinOn = today.plusDays(1))
        notifications().sync()
        today = today.plusDays(2)
        time = today.atTime(8, 0)

        notifications().sync()
        notifications().sync()
        ringAtTen()

        assertEquals("May be ready to thin.", text(showing().single()))
    }

    @Test
    fun `clearing the planting takes its notification down`() = runTest {
        val id = carrot()
        ringAtTen()

        garden.clearSquare(id, today, notes = null)
        notifications().sync()

        assertEquals(emptyList(), showing())
        assertNull(alarmAt())
    }

    @Test
    fun `a planting restored weeks later keeps its reminders and posts nothing old`() = runTest {
        val id = carrot()
        val rows = reminders.observeReminders().first().filter { it.plantingId == id }
        garden.clearSquare(id, today, notes = null)
        notifications().sync()

        today = today.plusWeeks(3)
        garden.undoClear(id)
        ringAtTen()

        assertEquals(rows, reminders.observeReminders().first().filter { it.plantingId == id })
        assertEquals(emptyList(), showing())
    }

    @Test
    fun `logging a harvest takes down the harvest notification`() = runTest {
        val id = carrot(thinOn = today.plusDays(20))
        val harvest = reminders.observeReminders().first()
            .first { it.plantingId == id && it.type == ReminderType.Harvest }
        reminders.update(harvest.id, ReminderDraft(today))
        ringAtTen()
        val posted = showing().size

        garden.harvests.log(id, today, details = null, today = today)
        notifications().sync()

        assertEquals(1, posted)
        assertEquals(emptyList(), showing())
    }

    @Test
    fun `moving a reminder takes its notification down and rings again on the new day`() = runTest {
        val id = carrot()
        ringAtTen()

        val later = today.plusDays(2)
        reminders.update(thin(id).id, ReminderDraft(later))
        notifications().sync()

        assertEquals(emptyList(), showing())
        assertEquals(later.atTime(10, 0), alarmAt())
    }

    @Test
    fun `with the permission refused or revoked nothing posts and the day still counts`() = runTest {
        carrot()
        shadowOf(manager).setNotificationsEnabled(false)

        ringAtTen()

        assertEquals(emptyList(), showing())
        assertTrue(NotificationPermission.isBlocked(context))
        assertEquals(today, store.lastRun())
    }

    @Test
    fun `turning notifications off cancels the alarm`() = runTest {
        carrot()
        notifications().sync()

        store.setOn(false)
        notifications().sync()

        assertNull(alarmAt())
    }

    @Test
    fun `a restart or update after a missed alarm rings at once, without duplicates`() = runTest {
        carrot()
        notifications().sync()
        alarms.scheduledAlarms.clear()
        time = today.atTime(13, 0)

        notifications().sync()
        assertEquals(today.atTime(13, 0), alarmAt())
        notifications().run()
        notifications().sync()

        assertEquals(1, showing().size)
        assertNull(alarmAt())
    }

    @Test
    fun `a time zone change moves the alarm to ten in the new zone`() = runTest {
        carrot()
        notifications().sync()
        val before = alarms.scheduledAlarms.single().triggerAtMs

        zone = ZoneId.of("America/Los_Angeles")
        notifications().sync()

        assertEquals(today.atTime(10, 0), alarmAt())
        assertEquals(3 * 60 * 60 * 1000L, alarms.scheduledAlarms.single().triggerAtMs - before)
    }

    @Test
    fun `the alarm stays at ten across a daylight saving change`() = runTest {
        // Clocks in New York go back on November 1.
        today = LocalDate(2026, 10, 31)
        time = today.atTime(8, 0)
        val after = LocalDate(2026, 11, 2)
        carrot(thinOn = after)

        notifications().sync()

        assertEquals(after.atTime(10, 0), alarmAt())
    }

    @Test
    fun `the manifest sends restarts, updates and clock changes to the receiver`() {
        val actions = listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )

        actions.forEach { action ->
            val intent = Intent(action).setPackage(context.packageName)
            val receivers = context.packageManager.queryBroadcastReceivers(intent, 0)
            assertNotNull(
                receivers.singleOrNull { it.activityInfo.name == ReminderReceiver::class.java.name },
                action,
            )
        }
    }
}
