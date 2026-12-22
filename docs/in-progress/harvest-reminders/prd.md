# PRD: Harvest dates and reminders

Status: Approved 2026-12-22 · Owner: Justin · [Review doc](https://claude.ai/artifact/2S1G9t6QGJGMvpvT3mUXFo) · [Tech spec](tech-spec.md) · [Design](design/)

## Problem

The gardener finds out a crop is ready by walking past it, and sometimes that's too late. Beans get tough, radishes go pithy, and zucchini turn into baseball bats while she's busy with work and family. With 5 beds and a spring and a fall window, in July she can have a dozen plantings coming due in different weeks.

The app already knows most of what she'd need. A planting linked to a seed packet shows "Ready around Aug 8" from the packet's days to maturity. But she only sees it if she opens that planting, and plantings without a packet have no date at all. Nothing tells her when to look.

This release builds on planting areas, which ships first: each planting is one area, sown or planted, with one date and one packet link.

## Goals

1. She sees what's coming due across all her beds in one place, without opening plantings one by one.
2. Her phone tells her when to go look, so she picks at the right time without keeping dates in her head.
3. Reminders work with no setup. Timing comes from the packet and her own defaults, and she changes it only where her garden runs differently.

Anything not described here is out of scope. Future ideas live in the [backlog](../../backlog.md).

## What it does

Each planting carries a set of reminders. The app fills them in from the packet and her defaults, and she can change any of them on that planting.

**Reminder types.** The release has exactly five. Fertilize is off by default, because many crops don't need it. The rest are on.

| Reminder | Fires by default | Example notification |
| --- | --- | --- |
| Plant | A planned planting's planted date | "Nantes carrots are planned for today in Bed 2." |
| Harvest | Planted date plus the packet's days to maturity, or days she types | "Cherokee Purple tomatoes in Bed 2 may be ready to pick." |
| Thin | Days after planting, from her default | "Carrots in Bed 2 may be ready to thin." |
| Fertilize | Days after planting, from her default; can repeat | "Tomatoes in Bed 2 may be due for fertilizer." |
| Custom | Whatever she sets | Her own words |

**Notifications.** Her phone notifies her only when a reminder asks her to do something, never just to report status. Each planting's reminder is its own notification, and the phone bundles the ones for the same action on the same day. Tapping one opens the planting. Its buttons are Mark done (Mark planted or Start harvest, where those fit) and Remind me later. Marking done from an old notification records the day she taps it. Notifications are on by default once she grants Android's notification permission. They arrive around 10 AM local time, and there's no time to set.

**Planned plantings.** A planned planting stays planned until she marks it planted. Until then To do shows only its Plant reminder, and the planting lists the rest as timing, such as "21 days after sowing". Once she marks it planted, those become dates. If the planned day passes, tapping the planting on the map asks "Did you plant it on Mon, Jul 13?" with Yes or Another day. Plantings the app already counts as planted stay that way.

**Settings, then per planting.** A cog in the Garden and To do headers opens Settings. There she turns notifications on or off, turns each usual reminder on or off for the whole garden, and edits the usual timing for new plantings. Switching a type off covers every planting, with a message and Undo. Plant is the exception: switching it off stops only its notifications. She can reset everything to the app's defaults after a confirmation.

On a planting she can change a reminder's timing, delete it, or add one, including Fertilize while it's off for the garden. Deleting a Harvest reminder keeps the harvest date, and a "Remind me" switch brings the reminder back. Turning off "Notify me about this planting" stops its phone notifications, and its reminders stay in To do.

**Timing comes from the packet or from her.** The packet's days to maturity set the harvest date. Where the packet has none, or there's no packet, she types the days herself. Thin and Fertilize start from her default for that type, and she can change them on any planting. Every date shows where it came from: the packet or her own entry. The app makes no suggestions in this release. LLM-suggested timing comes later, in a separate build that takes the app online.

**Repeating.** Any reminder can repeat every N days, until a set date or until the planting is cleared, whichever comes first. The next round counts from the day she did the last one. If she doesn't mark a round, it gives way to the next.

**What happened last time.** Timing never changes by itself, because she may move a date only to suit her week. Every planting starts from the packet or her usual timing. When she plants the same crop and variety again, the app says how long it took, such as "Last time, you thinned these after 26 days". It's a line of text, and she changes the timing herself if she wants to. This covers Thin, Fertilize and Harvest, and appears after she marks the crop planted and when she edits the reminder.

**Custom reminders.** She writes one once, such as "Check for hornworms" 6 weeks after planting, or on a calendar date. It's saved to her own list so she can add it to other plantings.

**Delaying.** Gardens run slow or fast. "Remind me later" on a notification opens that planting with a calendar that shows the day of the week, so a reminder that lands on a workday Monday can move to Saturday. She can do the same from To do or the planting. Moving a Plant reminder moves the planned planting's date with it.

**Wording.** Reminders and dates use conditional language: "may be ready", "around Aug 8". The app never states that something is ready or that she's late.

**On the planting.** Selecting a planting on the map shows its next reminder with a button to finish it, and its details list them all. A planting she's picking from shows "Harvesting since Aug 8", and its Fertilize reminders continue. Sprouting never gets a reminder or a notification.

**To do.** A tab between Garden and History holds every reminder across all beds, as a list or a calendar. The list puts Today first, then Earlier for anything she hasn't marked.

- Tapping a line shows its actions: Planted, Start harvest or Done, then Edit and Delete (Cancel plan for a planned crop). Deleting asks her to confirm.
- Marking something done after its day asks which day she did it.
- The same action on the same day is one line once it covers 2 plantings. She unticks any she skipped and marks the rest done together.
- Thin and one-time custom reminders leave Earlier after 7 days. Plant and Harvest stay until she answers.
- "Clear reminders" empties Earlier for the whole garden and removes those notifications. It marks nothing done and has Undo.

**Timing follows the packet as written.** Days to maturity count from whatever the packet counts from, seed or transplant, for sown and planted crops alike.

**Harvest logging** is its own PRD and ships after this release. This release includes starting a harvest and its date. Recording picks and amounts over weeks or months follows with logging.

## Success

1. On Justin's phone, with test plantings backdated so each of the five types falls due, each notification arrives between 10 and about 11 AM and opens its planting.
2. "Remind me later" opens the right planting and moves that reminder to the day she picks. Turning off "Notify me about this planting" stops that planting's notifications and leaves its reminders in To do.
3. Through the spring season, the household doesn't miss a planting, thinning or harvest window it would have caught with a calendar or sticky note, and doesn't turn notifications off app-wide.

## Backlog items this covers

"Expected harvest dates and reminders", "Thinning reminders", and the reminder half of "Harvest reminders and logging".
