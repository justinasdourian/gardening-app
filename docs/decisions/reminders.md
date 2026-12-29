# Reminders decisions

Harvest dates, reminders and notifications. Newest first. The design is in the [tech spec](../shipped/harvest-reminders/tech-spec.md). Other areas: [decisions index](README.md).

## 2026-12-25: On the iPhone

- **The iPhone schedules up to 60 notifications ahead** instead of waking to decide, stacks a day's by itself with no summary line, and keeps "Marked done." until she clears it or opens the app. See [iOS decisions](ios.md).

## 2026-12-23: A done day before the planted date

- **A finished reminder reads just "Done"** when the planted date has moved past its done day. The day stays stored, so moving the date back shows it again. Rejected: clearing the stored day, or marking it not done.

## 2026-12-22: Notifications and Settings

- **One inexact alarm**, for the next day with something to say. An alarm that was set and never rang (a restart or an update) rings at once, so changes made in the app never push today's notifications to tomorrow. Rejected: one alarm per reminder.
- **A run before 10 AM covers only up to yesterday**, and the first run ever treats yesterday as done, so past dates don't notify after an update.
- **"Today" wording only on the day itself.** A catch-up or early notice names the date instead.
- **The app keeps notifications in step while it's open** by watching the data from `MainActivity`; receivers sync on their own. Rejected: watching from `Application`, which would run under every test.
- **Turning notifications off leaves posted ones up.** Answering, moving or clearing a reminder takes its notification down.
- **Undo travels in the notification's intent**, so it works after the process is gone. A planting change now carries its state before and after.

## 2026-12-22: To do and the garden bar

- **To do has its own view model** with its own reminder and planting editors, so its sheets open over To do. Rejected: sharing the map's, which would tie the two tabs' open sheets and messages together.
- **The list and calendar are worked out in `ui/todo/TodoSections.kt`**, plain functions of the plantings, reminders and today, which the garden bar uses too.
- **A group line needs 2 plantings**, not 2 reminders, so two of one planting's own reminders stay apart.
- **A late group asks its day once**, and the earliest day offered is when the last of its plantings went in.
- **A group marked planted asks nothing afterwards**, as in the design. One marked planted alone still asks "How much is left?".
- **The Settings cog comes with the Settings screen**, rather than a button that does nothing until then.

## 2026-12-22: Planting tray and reminder sheets

- **Undo restores only the planting fields the action changed**, and refuses once the planting has been cleared. Rejected: writing back the old row, which could bring a cleared crop back. Revised 2026-12-22 for [harvest logging](harvests.md): a clear's own Undo, and "Undo clear", can bring a planting back, when it is still cleared and its ground is open. Every other Undo still refuses.
- **A repeat never comes back overdue** after being marked done late or switched on: it counts on to today or later.
- **One message, on whatever is on top.** A sheet hides the screen behind it, so the open sheet shows the message. Rejected: one window-level host, which Compose doesn't offer over a modal sheet.
- **One reminder sheet at a time**, held by `ReminderEditor` and shared with To do later. Planting sheets sit under it.
- **Where the design is silent:** "May come up around" shows for sown crops until the last sprout day passes; the planting keeps its date and days-ago tags beside the new state tag; a new "Date" end for a repeat starts two months out.

## 2026-12-22: Data and date rules (schema v7)

- **Planned is a flag**, `plantings.isPlanned`, set when a date is saved in the future and cleared when she marks it planted. Rejected: comparing dates, because a plan outlives its date.
- **Plant and Harvest progress lives on the planting** (`isPlanned`, `harvestStartedDate`), and reminder rows hold only timing. Rejected: copying it onto the rows, which can drift.
- **Rounds and To do are worked out on read** by `ReminderSchedule` from the stored date and today. Rejected: a nightly job.
- **Rows are made for every type**, and switched-off ones are hidden, so turning a type on needs no backfill. A deleted reminder isn't remade when she edits the planting.
- **A harvest date is hers once it differs** from the packet's, so packet changes leave it alone.
- **Moving the planted date past a harvest start** moves the start to the planted date, since a harvest can't start before planting.
- **Deleting a packet** drops the harvest date that came from it on the planned plantings it unlinks, as picking no packet would.
- **Undo restores only what an action changed**: reminder rows, planting dates and flags, a usual timing and list entries.

## 2026-12-22: Harvest dates and reminders design

Justin approved the [design](../shipped/harvest-reminders/design/Main.dc.html) ([canvas](https://claude.ai/artifact/RxCaKKnc999rHUkx1gfLPv)) on 2026-12-22.

- **Planned stays planned** until she marks it planted. Until then To do shows only its Plant reminder. Rejected: turning planted by itself when the date passes, which records crops that never went in.
- **To do** is a tab: Today first, then Earlier. An unmarked repeat gives way to its next round, Thin leaves after 7 days, and Plant and Harvest wait for an answer. "Clear reminders" empties Earlier and marks nothing done. Rejected: "Clear all", because Clear means taking a crop out.
- **Same action, same day is one line** from 2 plantings up, with one button to mark them done.
- **Timing never changes by itself.** The app says how long it took last time in a line of text, and she changes the timing herself. Rejected: learning from her edits, since she may move a date only to suit her week, and the design's "Use 26 days" button, which Justin found unnecessary.
- **Fertilize, not Feed,** and off by default, because many crops don't need it. She can still add it to one planting.
- **Turning things off.** A type switched off covers every planting, with Undo. Plant off and "Notify me about this planting" off stop only notifications. Deleting a Harvest reminder keeps the harvest date.
- **Notifications arrive around 10 AM and she doesn't pick a time** (Justin, in the spec review). It's early enough to cover the day and late enough to be light out. Rejected: the time picker the design shows, and exact alarms, which need an extra permission screen.
- **Thin starts from her usual timing,** changeable on each planting. Rejected for now: a days-to-thin field on packets, which rarely print it.
