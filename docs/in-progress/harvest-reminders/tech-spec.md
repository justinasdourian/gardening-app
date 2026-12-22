# Tech spec: Harvest dates, reminders and notifications

Status: Approved 2026-12-22 · Owner: Justin · [Review doc](https://claude.ai/artifact/BERLjfYWzGHYftcyA4T8T1)

Implements the [PRD](prd.md) and the approved [design](design/). Schema v6 to v7, 4 PRs. `design/engine.js` has the exact behavior, `design/flow.js` its 27 acceptance flows (skip the time picker and "Use N days" steps), and [strings](design/strings.md) every key and plural. Running `design/build.py` beside a `project/` folder rebuilds all 47 boards.

Each planting gets its own reminders, stored on the phone. A To do tab lists them, the map and planting tray let her finish them, and one alarm turns them into notifications.

## Product decisions (Justin, 2026-12-22)

1. Ships before the rest of harvest logging, with Start harvest and its date only. Start and clear dates are saved from day one.
2. Thin starts from her usual timing, and she can change it on any planting. The packet sets only the harvest date.
3. Notifications arrive around 10 AM local time, up to about an hour late. **No time picker**, though the design shows one.

## Data model and migration

The planting is the truth for whether a crop is planned or being harvested. A reminder row holds only timing and what she did about it.

**`plantings`** gains `isPlanned` (default 0; replaces every `plantedDate > today` test, stays 1 on a canceled plan), `harvestStartedDate` (null; on or after `plantedDate`, null while planned) and `isNotifying` (default 1).

**`reminders`**, new:

| Column | Meaning |
| --- | --- |
| `id`, `plantingId` | Foreign key with RESTRICT, indexed. |
| `type` | `PLANT`, `HARVEST`, `THIN`, `FERTILIZE`, `CUSTOM`. At most one of each built-in type per planting. |
| `title`, `savedReminderId` | Custom only: up to 60 code points, and its list entry (SET NULL on delete, the title stays). |
| `dueDate` | The next date; null means none yet. Always null for `PLANT`, which uses `plantedDate`. |
| `isFixedDate` | A calendar date she picked for a custom reminder. Doesn't move with the planted date. |
| `everyDays`, `untilDate` | Repeat interval (1–999), optional last day. |
| `startingDays`, `source` | The days it began with, from `PACKET`, `USUAL` or `HER`. |
| `daysBefore` | Days ahead to notify. Plant and Harvest only. |
| `firstDoneDate`, `lastDoneDate`, `isFinished` | Never set on Plant or Harvest. |
| `isDismissed` | Clear reminders took it out of To do. A new date resets it. |
| `isReminding` | Harvest only. Off after she deletes it; the date stays. |
| `isKept` | She added it here herself, so it stays on while its type is off. |

**`usual_reminders`**, new: `type` (key), `isOn`, `days`, `everyDays`. A missing row means the default, so Reset deletes rows. Defaults: Plant and Harvest on the day, Thin at 21 days, Fertilize off, at 28 days then every 14. **`saved_reminders`**, new: `id`, `title`, `days`, `everyDays`.

Notifications on or off goes in the existing preferences file. Whether we've asked for permission and when we last notified go in a second file under `noBackupFilesDir`, so a restored phone asks again.

**Migration 6 to 7** sets `isPlanned` on canceled rows and active rows dated after the update day, and inserts reminders for active plantings by the rules below (Fertilize rows too, hidden). Plantings in the ground stay planted. Past dates never notify.

**Glossary** gains reminder, round, usual timing, dismissed and harvesting. *Planned* becomes "an active planting not yet marked planted".

## Reminder rules

`ReminderSchedule` is plain Kotlin with JVM tests. Nothing runs at midnight: rounds and the To do list are worked out from the stored date and today on each read.

| Type | Created for | First date | Leaves To do unmarked | Marking it done |
| --- | --- | --- | --- | --- |
| Plant | Planned plantings | The planned date | Stays | Sets `plantedDate`, clears `isPlanned` |
| Harvest | Every planting | Planted date plus the packet's earliest days to maturity, else none | Stays | Sets `harvestStartedDate` |
| Thin | Sown plantings | Usual timing | After 7 days | Finishes it |
| Fertilize | Every planting, hidden while off | Usual timing | At its next round, or after 7 days if sooner | Next round counts from that day |
| Custom | When she adds it | What she sets | As Thin, or Fertilize if it repeats | Same |

- **To do** shows reminders of active plantings with a date that aren't finished, dismissed or off. Planned plantings show only Plant. Harvest drops out once harvesting starts; the rest carry on. Growing plantings with no harvest date each add an "Add a harvest date" line at the end, unless Harvest is off.
- **Switching a type off** hides it everywhere and clears `isKept`. Plant off stops only its notifications. With Harvest off, the planting still shows its date.
- **Clear reminders** moves each repeat in Earlier to its next round and dismisses the rest. Nothing is marked done.
- **Late.** Dated before today, it asks which day; otherwise one tap records today. The day is never after today, nor before the planted date (Plant has no minimum).
- **Fixing a day.** A finished reminder or "Last done" reopens the day picker. A repeat recounts from the new day; a finished one offers Mark not done.
- **Moving the planted date** shifts every reminder counted from it by the same days, except fixed dates and repeats already done once. A finished reminder that does not repeat moves too, so Mark not done brings it back on the right day.
- **Packet changes** (another packet, or new days to maturity through `SeedRepository.updatePacket`) move Harvest unless she set her own days, in the same transaction.
- **Planting form.** A date after today means planned, today or earlier means in the ground. On an existing planting this applies only when she changes the date.
- **Last time** is the newest other planting of the same crop, variety and sowing method with that milestone (first Thin, first Fertilize, harvest start), in days from its planted date. Looked up, never stored. A line of text only: **no "Use 26 days" button**, though the design shows one.
- **Grouping:** same name and day, from 2 plantings up.

**Repositories.** `ReminderRepository` owns reminders, usual timing and her list. `GardenRepository.plant`, `updatePlanting`, `clearSquare` and `cancelPlan` call it inside their transactions; the first two take `today`.

**Undo.** Each action returns a `ReminderUndo`: the reminder rows it touched and, if the planting changed, its dates and flags. Only those fields are restored. Undoing a canceled plan first checks the ground is still open.

## Notifications

1. **Schedule.** `ReminderAlarms` sets one `setAndAllowWhileIdle` alarm for the next 10 AM with something to notify. The hour is a constant. Reset it when reminders or settings change, and after a restart, app update, or clock or time zone change. Android [delivers it within an hour](https://developer.android.com/develop/background-work/services/alarms), later in battery saver.
2. **Fire.** `ReminderReceiver` posts each reminder whose notify day is after the last run and up to today, looking back 3 days at most, then records the run and sets the next alarm.
3. **Post.** One per planting and reminder, grouped by action and day with a summary. At most 40 a run.
4. **Remove** a notification when its reminder is finished, moved, deleted, cleared or canceled in the app.

Mark done, Mark planted and Start harvest work without opening the app, record the tap day, then show the result with Undo for 5 minutes. Remind me later opens the planting with that reminder's calendar. Tapping opens the planting.

Skip when notifications, "Notify me" or the type is off, or the planting is planned and it isn't Plant.

**Permission.** On Android 13 and up, ask once, after the first planting with reminders is saved and "How much is left?" has closed. If the phone blocks notifications, the Settings switch reads off and opens the phone's settings. The manifest gains `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED`.

## Screens and state

- **Shared.** `ui/reminders/` holds the edit sheet, day picker, add sheet and dialogs, driven by one `ReminderEditor` that both view models hold, as `YardViewModel` holds `PlantingEditor`. The planting sheets move from `YardOverlay` to `ui/planting/PlantingSheets`, so To do can open them.
- **Messages.** `YardMessage` becomes `Message` in `ui/components/`, with several arguments and optional Undo. An open sheet needs its own message area, or the message hides behind it.
- **`MonthCalendar`** serves the edit sheet, day picker and To do. Weeks start on the phone's first day.
- **To do.** `ui/todo/` with a pure `TodoSections`. Re-reads today on resume.
- **Garden.** The selected tray gains the Next line (button within 7 days) and "Did you plant it on…?". The next-reminder bar hides while a tray, the add-a-bed panel or the welcome is open.
- **Settings.** `ui/settings/`, full screen over either tab from a saved flag in `GardenApp`. Back returns to that tab.
- **From a notification.** `MainActivity` becomes `singleTop` and passes planting and reminder ids to `GardenApp`. A planting cleared since just opens the map.
- **After planting,** one at a time: How much is left, the planting if there's a "Last time", then the permission question.
- **Names** are as she typed them: "Nantes Carrot", never pluralized.
- **Accessibility.** Checkboxes, switches and expanding lines expose their state; calendar days read date and count. At 2x, chips and buttons wrap and Save stays on screen.

**Where the design is silent.** Keep Edit on the planting tray, and spacing and depth on one line; the Harvest line replaces the "Ready around" card. Tapping "Harvesting since" reopens the day picker with Mark not done. Fit all beds and messages move above the garden bar. About Heirloom is a plain version line. Updaters with plantings are asked about notifications on first opening To do.

## Engineering calls

Rejected: comparing dates for planned (a plan outlives its date), copying Plant and Harvest progress onto reminders (drift), a nightly job, WorkManager (hours of drift, a new library), exact alarms (a permission screen), and a "notified" mark per row (the last-run date covers restarts and backdating).

## Test plan

| Layer | Tests |
| --- | --- |
| `ReminderSchedule` | Every rule above; several missed rounds; until date; early, on the day, late; 7-day limit both sides; shifting; month ends, leap day |
| `TodoSections` | Today before Earlier; Sunday and Monday week starts; December into January; groups of 1, 2, 30 |
| Migration | Growing, planned, cleared, canceled, archived bed; with and without a packet or its days |
| Repository | Right set on planting; overdue plan survives a note edit; packet change; type off, on, Undo; clear and Undo; canceled plan Undo with the ground taken; last time |
| Notifications | Next alarm; time zone change; phone off 2 and 10 days; nothing for past dates; each skip reason; Mark done and Undo with the app closed; permission refused |
| Compose UI | The flows in `flow.js`; edit sheet at 2x; message above an open sheet; Settings back to each tab |
| Empty states | No beds; no plantings; no reminders; all types off; only undated harvests; empty calendar day |

**Phone check after PR 4:** backdate plantings so all five types fall due, and check each notifies between 10 and about 11 AM, including after a night's sleep and a restart. New screens at default and 2x font. Update a copy of the current release's data.

## Build sequence

The feature branch is `claude/harvest-reminders`, cut from planting areas (`claude/project-thread-ja8oo4`). Merge that branch forward before each PR. This feature reaches `main` after planting areas. Line counts exclude tests.

**PR 1: Data and rules (~1,400).** Create in `data/`: `Migration6To7`, `Reminder`, `ReminderType`, `ReminderSchedule`, `ReminderRepository`, `ReminderUndo`, the three entities, `ReminderDao`. Change `Models`, `GardenDatabase`, `Converters`, `GardenRepository`, `SeedRepository`, `PlantingEntity`, `PlantingDao`, `SeedPacketDao`, `GardenApplication` and every `isPlanned(today)` caller. Add the glossary terms and the engineering entry in `docs/decisions/reminders.md`. Traps: three queries compare `plantedDate <= :today`; `GardenRepository` is over the size limit; new columns need `@ColumnInfo(defaultValue)`. Architect review after merge.

**PR 2: Planting tray, edit sheet, map tray (~1,700).** Create `ui/reminders/` (`ReminderEditor`, `ReminderOverlay`, `ReminderList`, `EditReminderSheet`, `RepeatFields`, `AddReminderSheet`, `WhenDoneSheet`, `ReminderDialogs`, `LastTimeLine`, `ReminderText`), `MonthCalendar`, `DaysStepper`, `Message`, `MessageHost`, `PlantingSheets`. Delete `YardMessage` and the "Ready around" strings. Traps: `PlantingEditor` and `YardScreen` are at the size limit; `StepperField` can't be typed in.

**PR 3: To do and the garden bar (~1,400).** Create `ui/todo/` and `NextReminderBar`. Change `GardenApp`, `GardenTab`, `MainActivity`, `YardScreen`, `YardUiState`. Trap: four tab labels must fit at 2x.

**PR 4: Settings, notifications, release (~1,700).** Create `ui/settings/`, `notifications/` (`ReminderAlarms`, `ReminderReceiver`, `ReminderActionReceiver`, `ReminderNotifier`, pure `NotificationPlan`) and `NotificationPermission`. README, release notes, `docs/voice.md` (Fertilize, To do), backlog. Traps: a receiver can't open the app on Android 12 and up, so Remind me later is an activity intent; Undo data travels in the intent; request codes differ per reminder and button; a receiver has about 10 seconds. Architect reviews the notification code.
