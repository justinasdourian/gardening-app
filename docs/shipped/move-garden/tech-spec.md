# Tech spec: Move gardens to the renamed app

Approved by Justin on 2026-12-29.

The first time the renamed app, `com.garden_planner`, opens, it copies the garden straight from the old app on the same phone. There are no files, buttons or questions. The old app’s garden is never changed or deleted.

This is built for the two phones that have Heirloom today, yours and your wife’s. The copying code comes out once both have moved.

## What happens on each phone

1. Install the last update to the current app, over the one that’s there.
2. Install the new Heirloom and open it. The garden is already there.
3. Check the garden, then uninstall the old app.

Do your phone first, then your wife’s.

Neither app says anything about the move: no message, welcome screen or “what’s new”.

- **After the move, the old app steps aside.** It stops sending reminders, and tapping its icon opens the new app, so nothing gets logged in the wrong place. If the new app is uninstalled, the old one works again with the garden as it was on moving day.
- **The old app’s last update is named “Old Heirloom” on the home screen,** so nobody uninstalls the wrong one.
- **The new app asks once to send notifications.** Android doesn’t let that permission carry over. Scanning a packet will also ask for the camera again.

## How it copies

Android keeps each app’s data private, so the old app needs one update that lets the new app read its garden. It hands the garden only to an app named `com.garden_planner` and signed with our release key.

1. Before the new app opens its own database, it checks for the old app. It copies only if its own garden is empty, so it can never overwrite anything.
2. The old app writes a clean copy of its database in one transaction and compares every row with the live garden.
3. The new app receives the database and the settings, then checks a fingerprint, the database’s own integrity check and the row count of every table.
4. It tells the old app the copy is good. The old app checks that nothing has changed since, then steps aside. If something has changed, the copy runs again.
5. The new app puts both files in place and opens the garden. If it’s interrupted before this, it copies again the next time it opens.

**If anything fails,** the new app throws away the partial copy and opens the old app instead, with no message. The garden there works as before, and the new app tries again the next time it opens.

**What moves:** all 8 tables, including beds, plantings, notes, history, seed packets, reminders, harvests and removed beds. Settings move too. The app stores no photos. Notification bookkeeping, such as the last day notified, starts fresh.

Rejected:

- **Saving to a file and loading it:** more steps for you and your wife, plus two Settings actions and their dialogs to build.
- **Keeping the old package for your two phones:** no move at all, but every release would need a second version, and neither phone could update from Play.

## Order

Version numbers are examples. You pick them.

1. PR 165 merges to `main`.
2. Build PR 1 merges to `main`, still under `com.gardeningapp`, and goes out as release 1.5.0.
3. Build PR 2 renames the app and adds the copying. It goes out as release 1.6.0, on GitHub.
4. Both phones move and are checked.
5. The first Play upload follows.

- **Built on `main` after PR 165, not on 1.4.1.** Both use the same version 8 database, so the update changes nothing in the garden. The release workflow also only builds from `main`.
- **Before 2.0.** Both phones move while both apps are on database version 8. `main` then merges into the crop timing and accounts branches, before accounts PR 5.
- **The signing key matters twice.** The copy works because both apps use the existing release key. Play can later update the same installs only if you give Play that key, as you decided on December 20.

## Proving nothing is lost

- **On the phone:** the row-by-row comparison and the checks above run on the real garden. The old garden stays until you uninstall that app.
- **Tests:** a garden that fills every column of every table arrives identical, along with its settings. So does an empty garden. A new app that already has a garden is left alone. A copy that fails or is interrupted at any step leaves the old garden as it was, and works on the next try. An app signed with another key is refused.
- **On your Pixel, before either release:** move a sample garden between the old and new test apps, then compare the two with `scripts/compare-gardens.py`. This also checks that the old app’s reminders stop and its icon opens the new app.

## The rename

| File | Change |
| --- | --- |
| `app/build.gradle.kts` | `applicationId` becomes `com.garden_planner`. The `.dev` suffix and `namespace` stay |
| `.claude/skills/verify-on-phone/SKILL.md` | New names in the commands. The rule to never touch the release app covers both packages |
| `README.md`, debug build line | `com.garden_planner.dev` |
| `docs/decisions/project.md`, `theme.md` | New entry in `project.md`. The four older lines that name the package point to it |
| `app/src/main/AndroidManifest.xml` | The home screen name goes back to Heirloom |

Kotlin packages, `shared/schemas`, the notification action names, the signing key and `iosApp/project.yml` stay. Help and the README need no moving instructions, because nobody else has the old app.

## Build PRs

Line counts are estimates and leave out tests. The app gets no new text except the “Old Heirloom” name.

| PR | What it delivers | Files | Lines |
| --- | --- | --- | --- |
| **1. Hand over the garden** | The checked copy, the provider that serves it, and stepping aside after the move | New `app/…/move/`, new `GardenCopy.kt` in `shared/src/androidMain/…/data/`, `AndroidManifest.xml`, `MainActivity.kt`, `notifications/ReminderReceiver.kt`, `docs/decisions/data.md` | 400 |
| **2. Rename and receive** | The rename table above and the first-open copy. Removes the serving code | `app/…/move/`, `GardenApplication.kt`, `app/build.gradle.kts`, `AndroidManifest.xml`, docs and skill above | 350 |

Build both before releasing 1.5.0, so the rehearsal covers the pair and the old app needs only one update. PR 2 waits on its branch until 1.5.0 is out. A small cleanup removes the receiving code after both phones have moved.

### Traps for the builder

- **Don’t copy the live `garden.db` file.** Recent changes sit in its `-wal` file. Copy the rows into a new database that uses a rollback journal.
- **Check the caller’s package and signing certificate in code.** A permission declared by one app may not be granted if the apps are installed in the other order.
- **Each app must declare the other under `queries`** in its manifest, or Android 11 and later hide it.
- **Every way in must wait for the copy.** The alarm and restart receivers can start the new app’s process before anyone opens it, and must not open an empty database first.
- **Move the database into place last,** with a rename. An interrupted copy then still looks empty and runs again.
- **Debug builds pair with debug builds,** `com.gardeningapp.dev` with `com.garden_planner.dev`, using the shared debug key.
