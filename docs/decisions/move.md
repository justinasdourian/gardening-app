# Move decisions

Handing the garden to the renamed app. Newest first. Other areas: [decisions index](README.md).

## 2026-12-29: The old app hands its garden to the renamed one

Implements PR 1 of the [move tech spec](../shipped/move-garden/tech-spec.md). `GardenMoveProvider` serves the copy under `<package>.move` to the renamed app only, matched by package and signing key: `prepare` returns SHA-256 fingerprints and row counts, two files are read, and `done` takes the database fingerprint and replies `moved`.

**Rows are read and written one by one.** Rejected: `ATTACH` and `INSERT … SELECT` on the live database, because attaching turns off Room's write-ahead log, and `VACUUM INTO`, which Android 8 doesn't have.

**`done` steps aside only if nothing changed since the copy.** It compares every row and the settings again, writing the marker in the same transaction, and replies `moved = false` otherwise. `prepare` and `done` first close the old app's screens, and drafts saved on leaving now finish even when the screen is gone. Every failure reaches the caller as `IllegalStateException`, because Android turns an `IOException` into an empty reply that looks like success.

**The renamed app calls `done` before it renames the database into place.** Killed in between, the old icon opens a renamed app with no garden, which copies again. The other order would leave both apps live with a garden each. If anything fails it opens the old app, and it must call `prepare` before doing so, which is what takes the garden back.

**The move is a marker file in `no_backup`,** so a restored phone never starts out stepped aside. The old app steps aside only while the marker exists and the renamed app is installed with the same key.

**Asking for a copy takes the garden back.** Only a renamed app with no garden asks, so `prepare` clears the marker. After a reinstall whose copy fails, the old app keeps working. The renamed app must therefore never ask again once it has a garden, even an emptied one.

**Reminders resume when the old app is next opened** after the renamed app is uninstalled, or at a restart or clock change. Rejected: keeping an alarm only to watch for that.
