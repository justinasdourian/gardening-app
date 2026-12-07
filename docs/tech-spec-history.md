# Tech spec: Planting history

Status: Approved · Owner: Justin · Last updated: 2026-12-06

## Summary

Planting history ships on schema v3, which adds three columns to `plantings`: notes, a canceled flag and the bed's name at clearing. The migration keeps all data. The app gets a two-tab shell (Garden, History) without a navigation library, and History is a new feature package that reads one repository query. Four build PRs; the first changes no UI.

This spec implements the [planting history PRD](prd-history.md) and follows the approved [design](https://claude.ai/artifact/GA67zhQtwR477yEXXagyja) (repo source: [docs/design/planting-history](design/planting-history/Main.dc.html)). Engineering calls here go into `docs/decisions.md` in the first build PR.

## Data model (schema v3)

Only `plantings` changes.

| Column | Type | Meaning |
| --- | --- | --- |
| `notes` | Text, null | The gardener's notes. Null when there are none. At most 5,000 characters. |
| `isCanceled` | Int (Boolean), not null, default 0 | A planned planting that was canceled before it went in. Only true on a cleared row. |
| `clearedBedName` | Text, null | The bed's name when the planting was cleared. Null while active. |

**Canceled is a flag, not a date trick.** Today a canceled plan is stored with its removal date equal to its planting date, the same as a crop pulled the day it went in. A flag makes the difference explicit and lets History, and later features, skip canceled plans with one condition. It keeps the existing rule that a canceled plan's removal date is its planned date, so nothing else about clearing changes. Alternatives: a status enum (active, cleared, canceled), rejected because active and cleared are already derived from `removedDate` and two sources would drift; deleting canceled rows, rejected because the PRD keeps them and their notes.

**Bed name as a snapshot column.** History shows the bed's name as it was at clearing. Copying the name onto the planting when it's cleared is one column and one write. Alternative: a bed-name history table with date ranges, rejected as more code for a question only clearing asks. While a planting is active, History shows the bed's current name through a join, so a rename shows up right away, as the PRD wants.

**Entity guards.** `PlantingEntity.init` rejects `isCanceled` on an active row and `clearedBedName` on an active row, the same way it guards `activeMarker`. Notes are cleaned in the repository: trailing whitespace trimmed, blank becomes null, internal line breaks kept. The 5,000 limit counts Unicode code points, so an emoji counts as one character, matching what the user sees in the counter.

**Migration 2 → 3.** Three `ALTER TABLE ADD COLUMN` statements, then two backfills:

- `clearedBedName` = the bed's current name for every cleared row. That's the best name we have, and the data is only days old.
- `isCanceled` = 1 where `removedDate = plantedDate`. This hides any crop that was really pulled the day it went in. That case is almost always a correction, the rows stay in the database, and the alternative (marking none) would show every canceled plan in History as a zero-day planting.

The migration covers Auto Backup too: a v2 backup restored onto a v3 install runs the same migration on first open. `fallbackToDestructiveMigration` stays banned.

## Repository API

`GardenRepository` stays the UI's only entry point. New models in `Models.kt`: `Planting` gains `notes: String?` and `isCanceled: Boolean`, and a new `HistoryEntry(planting: Planting, bedName: String)`.

| Function | Does | Fails with |
| --- | --- | --- |
| `plant(..., notes)` | Adds optional notes on a new planting | Notes over 5,000 → `IllegalArgumentException` |
| `updatePlanting(..., notes)` | Saves notes with the other fields of an active planting | Same |
| `clearSquare(plantingId, removedDate, notes)` | Clears, saves notes and copies the bed name, in one transaction | Existing failures |
| `cancelPlan(plantingId, today)` | Clears a planned planting with removal date = planned date and `isCanceled` set | Not planned on `today` → `IllegalStateException` |
| `updateNotes(plantingId, notes)` | Notes only, on any planting that isn't canceled, active or cleared | Canceled → `IllegalStateException` |
| `observeHistory(today): Flow<List<HistoryEntry>>` | Every non-canceled planting with `plantedDate <= today`, any bed including archived, newest planted first, then newest id | — |
| `observeHistoryEntry(plantingId): Flow<HistoryEntry?>` | One planting with its bed name, for the details screen; works for archived beds | — |

**Notes for canceled plans are read-only.** The PRD keeps them for a later release but nothing shows a canceled plan, so the repository refuses edits rather than let a stray call change hidden data.

**Planned plantings join History on their date.** The query takes `today`, and the History view model re-subscribes when `today` changes (it re-reads the clock on resume, like the yard). No background job.

**Bed name in one place.** The query selects `COALESCE(clearedBedName, beds.name)`, so the "as of clearing, current while growing" rule lives in SQL once, and the UI never sees the two columns.

## Search and grouping

Pure Kotlin in `ui/history/HistoryList.kt`, with JVM tests. Search runs in memory over the loaded entries: case-insensitive substring match on crop name and variety, using `CropNames.key` so extra spaces don't matter. Results are grouped under year headers by planted year, newest first.

In memory, not SQL `LIKE`: one gardener's history is at most a few thousand rows, filtering on every keystroke is instant at that size, and it avoids escaping wildcards in a second query. Revisit if a profile ever shows it.

## App shell and tabs

`MainActivity` shows a new `GardenApp` composable: a `Scaffold` with a Material 3 `NavigationBar` holding Garden and History. The selected tab is `rememberSaveable`. Each tab's content sits in a `SaveableStateHolder` keyed by tab, so the map's `YardViewport` (already `rememberSaveable`) keeps its zoom and position when the user switches away and back. Both view models are scoped to the activity, so neither reloads on a switch. System back on History returns to Garden; back on Garden leaves the app.

**No navigation library yet.** Navigation 3 is stable and is the likely choice once Inventory brings deeper screens, but multiple back stacks there is a recipe, not built in, and keeping a hidden tab's saved state is exactly the part we'd have to verify. Two tabs and one details view don't need it. Alternatives: Navigation 3 now, deferred for the reason above; Navigation Compose 2.x, rejected because new Compose work should start on 3.

**History details and the notes editor are full screens.** The History tab keeps a small saveable stack of what's open (list, details for a planting id, notes editor for a planting id), and a `BackHandler` pops it. The map opens the same notes editor from its square sheet, so the editor is a shared full-screen composable shown above the tab content, not a History-only screen. Leaving it with unsaved edits asks "Discard your changes?". Data comes from `observeHistoryEntry` and `updateNotes`.

**Insets and edit mode.** The map currently draws edge to edge to the bottom of the screen. With a tab bar, the yard's bottom controls sit above it. The tab bar hides while a bed is in edit mode, so the edit tray keeps its current spot; `YardRoute` reports whether it's editing and `GardenApp` hides the bar.

## UI state

- `ui/history/`: `HistoryRoute`, `HistoryScreen`, `HistoryViewModel`, `HistoryUiState`, plus the details screen. State holds the search text, the grouped rows and which empty state applies. Each row carries crop, variety, bed name, planted date, removed date or null for growing, days in ground and the first non-blank line of the notes.
- `ui/notes/`: the full-screen notes editor with its own small view model (load by planting id, edit, save, discard check), a counter near the 5,000 limit, and explicit Save. One editor serves both entry points, so the limit and discard rules live once.
- Days in ground: removed date minus planted date for a cleared planting, today minus planted date while growing, using the existing `daysBetween`.
- The map's square sheet gains a Notes card (planned plantings too) that opens the editor. Clear becomes a bottom sheet with the date and optional notes, prefilled, saved through `clearSquare` in one call. Cancel plan keeps its dialog with no notes and calls `cancelPlan`.

## Testing

| Layer | Kind | Covers |
| --- | --- | --- |
| Migration 2 → 3 | Robolectric, same hand-built approach as 1 → 2 | Active, cleared, same-day and future-canceled rows; renamed bed; all rows kept; backfills correct; v3 schema validates |
| `PlantingEntity` | Plain JVM | Canceled or bed name on an active row rejected |
| `GardenRepository` | Robolectric, in-memory Room | Notes cleaned and limited (5,000 ok, 5,001 rejected, emoji counted once); clear copies the bed name; rename after clear doesn't change History, rename while growing does; archived bed's plantings in History; canceled and planned excluded; planned row appears when `today` reaches it; cancelPlan on a non-planned planting rejected; notes on canceled rejected |
| `HistoryList` | Plain JVM | Search matches crop and variety, any case and spacing; year grouping and order; no match |
| `HistoryViewModel` | Robolectric | Empty states; search narrows; today change brings in a planned row |
| `GardenApp` and History screens | Compose UI | Switching tabs keeps the map's zoom; empty History; search; open details and save notes |

**Empty states to cover:** a new install with no beds; beds with only planned crops (History is empty though the map isn't); search with no match; a planting with no notes (no notes line in the row).

## Build sequence

Each PR leaves the app working, runs as a build thread on the Lenovo and passes the local check before pushing.

1. **Data layer v3.** Schema, migration and test, entity guards, repository functions, glossary entries (Notes, Canceled, History) and the decisions entry. Cancel plan switches to `cancelPlan` so new data is right from day one. No visible change.
2. **Notes on the map.** The notes editor, the Notes card on the square sheet, and Clear as a bottom sheet with notes. Ships useful on its own: notes start being written before History exists.
3. **Tabs and the History list.** `GardenApp`, the tab bar (hidden in bed edit mode), saved map state across switches, insets, and the History list with search, year headers and empty states.
4. **History details.** The details screen from History, opening the notes editor from it, and back handling through the stack.

PRs 2 and 3 can run in either order after 1; 3 then 4. If PR 3 is small after design, 3 and 4 merge into one.

## Product questions

None open. The PRD's decisions cover everything this spec needs. One call worth knowing about: the migration hides past same-day pulls along with canceled plans, explained under Migration.

Justin decided on 2026-12-06 that History details only edits notes, growing crops included. Clearing stays on the map.
