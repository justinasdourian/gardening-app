package com.gardeningapp.notifications

import com.gardeningapp.ui.components.Lock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import platform.Foundation.NSUserDefaults

private const val KEY = "keptTaps"
private const val BUTTON = "button"
private const val AT = "at"
private const val ID = "id"
private const val TITLE = "title"
private const val BODY = "body"
private const val REMINDER_ID = "reminderId"
private const val PLANTING_ID = "plantingId"
private const val DUE = "due"
private const val UNDO = "undo"

/**
 * [KeptTaps] in the app's defaults, which iOS takes over as soon as they are set. It keeps what answering a tap needs
 * of the notification, not how it looked.
 */
internal class DefaultsKeptTaps(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) : KeptTaps {
    // A tap is added on the main thread while another is removed off it, and each rewrites the whole list.
    private val lock = Lock()

    override fun add(tap: Tap) = lock.withLock { save(all() + tap) }

    override fun all(): List<Tap> = lock.withLock {
        defaults.arrayForKey(KEY).orEmpty().mapNotNull { (it as? Map<*, *>)?.toTap() }
    }

    override fun remove(tap: Tap) = lock.withLock { save(all() - tap) }

    private fun save(taps: List<Tap>) = defaults.setObject(taps.map { it.toValues() }, KEY)

    private fun Tap.toValues(): Map<Any?, *> = buildMap {
        put(BUTTON, button.name)
        put(AT, at.toString())
        put(ID, notification.id)
        put(TITLE, notification.title)
        put(BODY, notification.body)
        put(REMINDER_ID, notification.reminderId.toString())
        put(PLANTING_ID, notification.plantingId.toString())
        put(DUE, notification.due.toString())
        notification.undo?.let { put(UNDO, it) }
    }

    private fun Map<*, *>.toTap(): Tap? {
        fun text(key: String): String? = this[key] as? String
        val notification = IosNotification(
            id = text(ID) ?: return null,
            title = text(TITLE) ?: return null,
            body = text(BODY) ?: return null,
            category = null,
            thread = null,
            reminderId = text(REMINDER_ID)?.toLongOrNull() ?: return null,
            plantingId = text(PLANTING_ID)?.toLongOrNull() ?: return null,
            due = text(DUE)?.let(LocalDate::parse) ?: return null,
            undo = text(UNDO),
        )
        return Tap(
            button = Tap.Button.entries.firstOrNull { it.name == text(BUTTON) } ?: return null,
            notification = notification,
            at = text(AT)?.let(LocalDateTime::parse) ?: return null,
        )
    }
}
