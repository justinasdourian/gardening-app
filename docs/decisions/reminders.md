# Reminders decisions

Harvest dates, reminders and notifications. Newest first. Engineering calls join this file with the first build PR; until then they're in the [tech spec](../in-progress/harvest-reminders/tech-spec.md). Other areas: [decisions index](README.md).

## 2026-12-22: Harvest dates and reminders design

Justin approved the [design](../in-progress/harvest-reminders/design/Main.dc.html) ([canvas](https://claude.ai/artifact/RxCaKKnc999rHUkx1gfLPv)) on 2026-12-22.

- **Planned stays planned** until she marks it planted. Until then To do shows only its Plant reminder. Rejected: turning planted by itself when the date passes, which records crops that never went in.
- **To do** is a tab: Today first, then Earlier. An unmarked repeat gives way to its next round, Thin leaves after 7 days, and Plant and Harvest wait for an answer. "Clear reminders" empties Earlier and marks nothing done. Rejected: "Clear all", because Clear means taking a crop out.
- **Same action, same day is one line** from 2 plantings up, with one button to mark them done.
- **Timing never changes by itself.** The app says how long it took last time in a line of text, and she changes the timing herself. Rejected: learning from her edits, since she may move a date only to suit her week, and the design's "Use 26 days" button, which Justin found unnecessary.
- **Fertilize, not Feed,** and off by default, because many crops don't need it. She can still add it to one planting.
- **Turning things off.** A type switched off covers every planting, with Undo. Plant off and "Notify me about this planting" off stop only notifications. Deleting a Harvest reminder keeps the harvest date.
- **Notifications arrive around 10 AM and she doesn't pick a time** (Justin, in the spec review). It's early enough to cover the day and late enough to be light out. Rejected: the time picker the design shows, and exact alarms, which need an extra permission screen.
- **Thin starts from her usual timing,** changeable on each planting. Rejected for now: a days-to-thin field on packets, which rarely print it.
