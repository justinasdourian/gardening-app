package com.gardeningapp.ui.components

/**
 * Whether the status bar's icons are white, where screens and dialogs share one window, as on an iPhone. Of the
 * screens with a [claim], the newest wins, and the one under it returns when it is [release]d. While something
 * [cover]s the app, the icons are dark. [onChange] hears each change from dark, which is where they start.
 */
class StatusIconClaims(private val onChange: (areWhite: Boolean) -> Unit) {
    // Claiming again keeps the owner's place.
    private val claims = LinkedHashMap<Any, Boolean>()
    private var covers = 0
    private var areWhite = false

    fun claim(owner: Any, isWhite: Boolean) {
        claims[owner] = isWhite
        update()
    }

    fun release(owner: Any) {
        claims.remove(owner)
        update()
    }

    fun cover() {
        covers++
        update()
    }

    fun uncover() {
        check(covers > 0) { "Nothing covers the app" }
        covers--
        update()
    }

    private fun update() {
        val isWhite = covers == 0 && claims.values.lastOrNull() == true
        if (isWhite == areWhite) return
        areWhite = isWhite
        onChange(isWhite)
    }
}
