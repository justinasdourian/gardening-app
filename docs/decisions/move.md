# Move decisions

Handing the garden to the renamed app. Newest first. Other areas: [decisions index](README.md).

## 2026-12-29: The receiving code is removed

Both phones have moved, so the app no longer copies a garden from the old one. `GardenImport`, its prompt and the manifest's view of the old app are gone, and the entries below describe what they did.

## 2026-12-29: The notification prompt shows as the garden arrives

The notification permission can't move to the new app, and until it is granted a due reminder posts nothing. So when a copy has just finished, Android's own prompt shows at once, only if the old app was allowed to notify and her switch is on (Justin, 2026-12-29). Either answer marks her as asked. Rejected: waiting for To do or the next new planting, as on a fresh install, which can miss days of reminders.

The "just arrived" fact is kept only in memory. If the app is killed before the prompt shows, she is asked at To do as anyone else is.

## 2026-12-29: The app is renamed and copies the garden when first opened

PR 2 of the [move tech spec](../shipped/move-garden/tech-spec.md). The application id is `com.garden_planner` (debug `com.garden_planner.dev`). The namespace, source package, notification action names and signing key stay `com.gardeningapp`'s. The serving code from PR 1 is gone: it lives on in the old app's last release.

**The database file is the saved fact.** `GardenImport` copies only while there is none and the old app is installed with the same key, so it never asks the old app again once a garden arrived. An app with the old name and another key is ignored, as `com.gardeningapp` is a name anyone could use. While a copy is owed, the screen, alarms, restarts and notification buttons leave the database alone.

**The splash isn't held during the copy.** Holding it redraws every frame, so the main thread never idles and Android may not close the old app's screen in time. The window takes the splash color instead, and the activity recreates once the garden is in place. Rejected: holding the splash.

**A garden that changed during the copy is copied again, three times at most,** then it waits for the next open like any other failure.

## 2026-12-29: The old app hands its garden to the renamed one

Implements PR 1 of the [move tech spec](../shipped/move-garden/tech-spec.md). `GardenMoveProvider` serves the copy under `<package>.move` to the renamed app only, matched by package and signing key: `prepare` returns SHA-256 fingerprints and row counts, two files are read, and `done` takes the database fingerprint and replies `moved`.

**Rows are read and written one by one.** Rejected: `ATTACH` and `INSERT … SELECT` on the live database, because attaching turns off Room's write-ahead log, and `VACUUM INTO`, which Android 8 doesn't have.

**`done` steps aside only if nothing changed since the copy.** It compares every row and the settings again, writing the marker in the same transaction, and replies `moved = false` otherwise. `prepare` and `done` first close the old app's screens, and drafts saved on leaving now finish even when the screen is gone. Every failure reaches the caller as `IllegalStateException`, because Android turns an `IOException` into an empty reply that looks like success.

**The renamed app calls `done` before it renames the database into place.** Killed in between, the old icon opens a renamed app with no garden, which copies again. The other order would leave both apps live with a garden each. If anything fails it opens the old app, and it must call `prepare` before doing so, which is what takes the garden back.

**The move is a marker file in `no_backup`,** so a restored phone never starts out stepped aside. The old app steps aside only while the marker exists and the renamed app is installed with the same key.

**Asking for a copy takes the garden back.** Only a renamed app with no garden asks, so `prepare` clears the marker. After a reinstall whose copy fails, the old app keeps working. The renamed app must therefore never ask again once it has a garden, even an emptied one.

**Reminders resume when the old app is next opened** after the renamed app is uninstalled, or at a restart or clock change. Rejected: keeping an alarm only to watch for that.
