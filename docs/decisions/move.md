# Move decisions

Handing the garden to the renamed app. Newest first. Other areas: [decisions index](README.md).

## 2026-12-29: The old app hands its garden to the renamed one

Implements PR 1 of the [move tech spec](../shipped/move-garden/tech-spec.md). `GardenMoveProvider` serves the copy under `<package>.move` to the renamed app only, matched by package and signing key: `prepare` returns SHA-256 fingerprints and row counts, two files are read, and `done` marks the move.

**Rows are read and written one by one.** Rejected: `ATTACH` and `INSERT … SELECT` on the live database, because attaching turns off Room's write-ahead log, and `VACUUM INTO`, which Android 8 doesn't have.

**The move is a marker file in `no_backup`,** so a restored phone never starts out stepped aside. The old app steps aside only while the marker exists and the renamed app is installed with the same key.

**Asking for a copy takes the garden back.** Only a renamed app with no garden asks, so `prepare` clears the marker. After a reinstall whose copy fails, the old app keeps working. The renamed app must therefore never ask again once it has a garden, even an emptied one.

**Reminders resume when the old app is next opened** after the renamed app is uninstalled, or at a restart or clock change. Rejected: keeping an alarm only to watch for that.
