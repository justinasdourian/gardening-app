package com.gardeningapp.notifications

import kotlinx.datetime.LocalDateTime

/** A button that records something, tapped on [notification] at [at]. */
internal data class Tap(val button: Button, val notification: IosNotification, val at: LocalDateTime) {
    enum class Button { Done, Undo }
}
