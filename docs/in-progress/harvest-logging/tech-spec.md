# Tech spec: Harvest logging

Status: Approved 2026-12-22, in build · Owner: Justin · [Review doc](https://claude.ai/artifact/39cNw83uLvgSTrh1yJZvzo)

Harvest logging takes one new table, no change to existing data, and two build PRs.

Implements the [PRD](prd.md) and the approved [design](design/) ([canvas](https://claude.ai/artifact/8oV8YKVdFy8ekbBiSviqXE)). Written against `main` at 251c441, which has harvest reminders and the tab bar fix. `design/engine.js` has the exact behavior and `design/flow.js` its 19 acceptance flows.

## Behavior the design doesn’t show (approved by Justin, 2026-12-22)

1. **A harvest can’t fall before planting.** Once harvests are logged, Edit planting won’t accept a planted date after the first one.
2. **A planting can’t come out before its last logged harvest. With nothing logged, it can’t come out before the day she tapped Start harvest** (decided 2026-12-23). The clear sheet’s calendar starts there. The harvest being saved with “Clear planting” counts as logged, so that switch only hides for a day before a later harvest.
3. **Correcting “Harvesting since”.** Tapping it still opens the calendar when she started the harvest herself, but the calendar ends at her first logged harvest. When the date comes from a logged harvest, the tag isn’t a button, and she edits that harvest instead. “Mark not done” shows only when nothing is logged.
4. **Undo after a clear keeps any notes she typed while clearing.**
5. **“Undo clear” also hides when a planned crop has claimed the ground, or the bed has been removed.** Planned crops already block planting.
6. **“Last time” prefers the same seed.** It uses the newest past planting from the same packet or packet year. With none, it uses the newest of that crop, variety and sowing method. This follows the PRD and applies to Thin and Fertilize too. It leaves out the harvest length if that planting is still growing, or was started and cleared on the same day.

## Data model and migration (schema v7 to v8)

A new `harvests` table holds one row per harvest:

| Column | Meaning |
| --- | --- |
| `id` | Key. Undo puts a deleted harvest back under the same id. |
| `plantingId` | The planting. Foreign key with RESTRICT, indexed. |
| `date` | The day she picked. Several harvests can share a day. |
| `details` | Her description, or null. Cleaned and limited like notes (5,000 characters). |

**The harvest start is worked out, not stored.** `plantings.harvestStartedDate` keeps its column and now means only the day she tapped Start harvest. The start the app shows is the earlier of that day and her first logged harvest. Every value stored today came from Start harvest, so existing data is already right.

- The planting queries add `firstHarvestDate` (`SELECT MIN(date)` from `harvests`).
- The `Planting` model’s `harvestStartedDate` becomes the worked-out start, so To do, notifications and the Harvest reminder follow a logged harvest with no rule changes. A new `ownHarvestStartDate` holds the stored day.

**Migration 7 to 8** creates the table and its index and changes no existing row.

**Glossary** (`docs/code-style.md`): add *Harvest* (one logged picking: a day and optional details) and *Harvested* (a cleared planting’s harvest, from its start to the day it came out). *Harvesting* becomes “a planting she has started picking from, by logging a harvest or tapping Start harvest”.

## Harvest rules

The repositories enforce these. The screens check first only so she never meets an error.

| Action | Allowed when | What it does |
| --- | --- | --- |
| Log | Growing or harvesting, not planned. Day from planting to today. | Adds a row. The first one starts the harvest, and the Harvest reminder leaves To do. |
| Log and clear | Same, and no later harvest is logged | Adds the row and clears on that day, in one transaction. Existing notes stay. |
| Edit | Any planting, cleared ones too. Day from planting to today, or to the day it came out. | Changes the row. The start moves with it. |
| Delete | Any planting, cleared ones too | Removes the row. With no harvest left and no Start harvest of her own, the planting goes back to growing and its Harvest reminder returns. |
| Clear | On or after the last harvest, or her Start harvest day when nothing is logged | As today, and now returns an Undo. |
| Undo clear | The bed is on the map, and nothing growing or planned overlaps the ground | Empties the removal date and the saved bed name. Harvests, notes and reminders stay. |

**Undo.** `ReminderUndo` now covers more than reminders, so it becomes `GardenUndo` and gains the harvest rows an action added, changed or deleted. Undo still restores only what the action changed.

This revises one logged decision. `docs/decisions/reminders.md` says Undo refuses once a planting has been cleared, so an old Undo can’t revive it. That stays true for every other action. Only the clear’s own Undo, and “Undo clear”, can bring a planting back. Both check in the same transaction that the planting is still cleared and the ground is open.

**Reminders after an undone clear.** Their rows were never deleted, and rounds are worked out on read, so a planting restored weeks later gets the right list without old notifications. Restoring also re-reads the packet’s days to maturity, in case they changed meanwhile.

**Harvest length** is the days from the start to the day it came out, or to today while harvesting. Under 14 days it shows days, then weeks rounded to the nearest. A length of 0 isn’t shown.

## Screens and state

- **Log and edit sheet.** A new `ui/harvests/` package with one `HarvestEditor`, held by the Garden, To do and History details view models, as `ReminderEditor` is today. Its sheet opens over the tray, Details or a History page and returns there. Save stays pinned at the bottom, and turning on “Clear planting” scrolls its note into view. The delete question sits over the sheet, so “Keep harvest” loses nothing she typed.
- **Clear switch.** If she turns it on and then picks a day before a later harvest, the switch hides and counts as off. The prototype would still clear.
- **Tray.** Basket, “Harvesting since” and “Last harvest 2 days ago”, wrapping at large fonts. Log harvest is the filled button while harvesting or from 7 days before the harvest date, and a text button before that. The tray loses Start harvest. To do, notifications and the Harvest reminder keep it.
- **Details.** The Harvests section shows the latest 3, then “Show all”. It appears whenever Log harvest is the main button.
- **Map basket.** Drawn in code with the other planting art, 14 to 22 dp depending on zoom, at the end of the label’s first line. Without room there it moves to a corner. The crop name is never cut for it. An area under 16 dp on a side at the current zoom draws no basket, and screen readers still say “harvesting”.
- **History list.** “Harvesting” with the basket replaces “Growing” on plantings she’s picking from.
- **History details.** Adds the Harvesting or Harvested row, the full harvest list, “Undo clear”, and a place for banners, which this screen doesn’t have today. The “put back” banner has an Undo too, as in the prototype.
- **After Undo on the map,** the planting is selected again, unless she has opened something else.
- **Banners with Undo** already stay for 10 seconds, so there’s nothing to build for that.

## App text

Every new and changed string, and the shipped banners to shorten in PR 1, are in [strings](design/strings.md). The copywriter has checked every line.

## Engineering decisions

| Decision | Rejected | Why |
| --- | --- | --- |
| Work out the harvest start from the log and her own Start harvest day | Storing the combined date and updating it on every change | Two copies can drift, and Undo would have to restore both |
| A `harvests` table | A dated list inside notes, or a JSON column on the planting | Edits, dates and later parsing need rows |
| Delete harvest rows for real | A deleted flag | Nothing else refers to them, and Undo holds the row |
| Put clearing, canceling and restoring in one internal class, `PlantingClearing` | Adding to `GardenRepository` | It’s 410 lines against a limit of 300, and log-and-clear needs the same code in its transaction |
| Move Undo out of `ReminderRepository` into its own `UndoRepository` | Growing it in place | It now spans plantings, harvests and reminders |
| Load harvests for growing plantings as one live map | A query per open sheet | A garden has few harvests, and reminders already work this way |
| Draw the basket in code | An image file | Map art is drawn per frame at any zoom, and this matches the crop icons |

PR 1 logs these in `docs/decisions/harvests.md` and updates the Undo rule in `docs/decisions/reminders.md`.

## Test plan

| Layer | Tests |
| --- | --- |
| Migration 7 to 8 | Growing, harvesting, planned, cleared and canceled plantings come through unchanged; the start day survives; the new table is empty and accepts a row |
| Harvest rules | Every row of the rules table, with the first and last allowed day; start from the log, from Start harvest, and from both; deleting the only harvest each way; two harvests in one day; planned plantings refused |
| Clear and Undo | Undo a clear, and a log-and-clear; notes kept; ground taken by a growing or planned crop; bed removed; an older Undo still can’t revive a cleared planting; restored weeks later, with the right reminders and no old notifications |
| Reminders | A logged harvest takes Harvest out of To do and its notification down; deleting it brings the reminder back |
| Last time | Same packet, same packet year, another year, no packet; still growing; 0, 13 and 14 days |
| Map label | Basket on the first line, moved to a corner, no label, area too small; the crop name never cut |
| Screens | The 19 flows in `flow.js`; sheet, delete dialog and tray at 2x font; banner above an open sheet; editing from History |
| Empty states | No beds; no plantings; harvesting with nothing logged; a cleared planting with no harvests; a harvest with no details |

**Phone check after PR 2:** update a copy of the current garden’s data, then log, edit, delete, clear and undo on it. Check the new screens at default and 2x font, and the basket with the whole garden on screen and zoomed in.

## Build plan

Two PRs into a new `claude/harvest-logging` branch cut from `main`. Line counts are estimates and exclude tests and schema files.

### PR 1: Data, Undo on every clear, and banner fixes (about 1,400 lines)

This works on its own: clears can be undone from the banner and from History.

- **Create in `data/`:** `Harvest`, `HarvestRepository`, `PlantingClearing`, `UndoRepository`, `Migration7To8`, `entity/HarvestEntity`, `dao/HarvestDao`.
- **Rename:** `ReminderUndo` to `GardenUndo`, and its bundle file.
- **Change in `data/`:** `GardenDatabase`, `Models`, `PlantingDao`, `PlantingEntity` (comments), `GardenRepository`, `ReminderRepository`, `ReminderChange`, `ReminderSettings`, `PlantingReminders`. `SchedulePlanting` goes away: the reminder rules read the full `Planting`, so they see logged harvests.
- **Create in `ui/`:** `components/MessageUndo`, which takes Undo out of `ReminderEditor` so History can use it.
- **Change in `ui/`:** `PlantingEditor`, `ReminderEditor`, `PlantingSelection`, `YardViewModel`, `TodoViewModel`, `BedEditor`, `BedRemover`, `PlantingMover`, `HighlightBanner`, `SeedsRoute`, `SettingsViewModel`, the History details files, plus `ReminderNotifications`, `GardenApplication` and `strings.xml`.
- **Docs:** decisions entries and glossary.
- **Traps:**
  - `GardenRepository`, `PlantingEditor` and `ReminderEditor` are already over the 300-line limit.
  - The notification Undo travels in an intent, and it never carries harvests.
  - Six test classes use the old banner text or keys: `MessageHostTest`, `YardScreenTest`, `YardRemovalTest`, `YardPlantingTest`, `YardViewModelTest` and `SettingsViewModelTest`.
- An architect review follows the merge.

### PR 2: Logging, the basket, History and release (about 1,600 lines)

- **Create in `ui/harvests/`:** `HarvestEditor`, `HarvestForm`, `HarvestSheet`, `HarvestOverlay`, `LogHarvestSheet`, `DeleteHarvestDialog`, `HarvestList`, `HarvestText`, `HarvestCallbacks`. Also `components/HarvestBasket`.
- **Change:** `SelectedPlantingTray`, `PlantingDetailsSheet`, `PlantingSheets`, `ClearSquareSheet`, `PlantingFormSheet`, `PlantingText`, `PlantingArt`, `LabelFit`, `YardBedDrawing`, `LiftedPlanting`, `Tag`, `RelativeDay`, `WhenDoneSheet`, `ReminderRows`, `LastTimeLine`, `PlantingFollowUp`, `ReminderRepository.lastTime`, the Garden, To do and History view models and screens, and `strings.xml`.
- **Docs:** README, release notes draft and backlog. README and release notes go through the copywriter before Justin sees them.
- **Traps:**
  - `YardViewModel` already combines five flows, the most one call takes. Group the reminder and harvest sheets.
  - Only the top sheet may show the banner. The harvest sheet sits above the reminder sheet and Details.
  - `relativeDay()` returns capitalized text. Use the lowercase keys in the tray.
  - The README says the app can’t record harvests yet, and `HistoryDetailsScreenTest` quotes the old notes hint.

Then, once for the whole feature: the phone check, design and copy sign-off, docs moved to `docs/shipped/`, and Justin’s OK to merge to `main`.
