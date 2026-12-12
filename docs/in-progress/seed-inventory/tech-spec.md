# Tech spec: Seed inventory

Status: Approved 2026-12-12 · Owner: Justin

## Summary

Seed inventory ships on schema v4: a new `seed_packets` table and an optional link from each planting to the packet it came from. The migration keeps all data. A Seeds tab joins the shell, the planting form offers matching packets, and renames reach seeds, plantings and History. The map loses its zoom and Add buttons in favor of gestures. Six build PRs; the first two change no UI, and the map PR depends on none of the others.

This spec implements the [seed inventory PRD](prd.md) and the accepted [design](https://claude.ai/artifact/DXBomAM6bYVZfmS4qPXNMg) (repo source: [design/](design/Main.dc.html)). Engineering calls go into `docs/decisions/` in the build PR that makes them.

## Product decisions

Two tradeoffs changed the PRD. Justin decided both on 2026-12-12, and the PRD matches.

1. **One-finger zoom starts on open ground only.** Double-tap-and-drag needs a wait after each tap to see whether a second follows (300 ms on Android). Starting it only on open ground keeps taps on beds instant; pinch or Fit all beds zooms out when a bed fills the screen. Rejected: zoom from anywhere, which delays every tap on a bed.
2. **Only plantings in the ground block deleting a packet,** the rule History uses. The packet sheet lists exactly those. Deleting a packet unlinks planned or canceled plantings. Rejected: any link blocking delete, which also needs a Planned tag on the sheet.

## Data model (schema v4)

New table `seed_packets`, one row per packet:

| Column | Type | Meaning |
| --- | --- | --- |
| `cropId` | Int, not null | Foreign key to `crops`, RESTRICT |
| `variety` | Text, null | Copied text, cleaned like a planting's |
| `year` | Int, null | Packed-for or saved year, 1900 to next year |
| `amount` | Text, not null | `FULL`, `SOME`, `LOW` or `EMPTY`; starts `FULL` |
| `seedCount` | Int, null | Seeds when full, 1 to 100,000 |
| `source` | Text, null | At most 100 characters |
| `notes` | Text, null | Same rules as planting notes (5,000 code points) |
| `amountPromptedOn` | Text (date), null | Last day the app asked "How much is left?" |

`plantings` gains `seedPacketId`, Int, null: foreign key to `seed_packets`, RESTRICT, indexed.

- **Amount is stored by name**, so it reads in a debugger and survives reordering the enum. Rejected: an ordinal Int.
- **The link is a column**, since a planting comes from at most one packet. Rejected: a join table, until a planting can draw from several.
- **The link must match the crop.** Variety may differ, because "just this packet" renames change only the packet. A packet's crop is locked once anything is planted from it; a crop typo is fixed by renaming the crop.
- **The prompt date lives on the packet** so "once per packet per day" survives a restart. Rejected: DataStore keyed by packet id, which leaves stale keys and restores separately from the database.

**Migration 3 to 4.** Create `seed_packets` and its index, then `ALTER TABLE plantings ADD COLUMN seedPacketId INTEGER REFERENCES seed_packets(id)` and its index. Existing plantings get null. A v3 Auto Backup restored onto v4 runs the same migration. If Room's schema check rejects the altered foreign key, rebuild `plantings` (create, copy, drop, rename); the test proves either way. `fallbackToDestructiveMigration` stays banned.

## Repositories

`GardenRepository` is already past the 300-line soft limit, so data access splits by subject in `data/`:

- `GardenRepository` keeps beds, plantings and History.
- `SeedRepository` (new) owns packets and planting links.
- `CropRepository` (new) owns the crop catalog: creating crops, type-ahead and renames. The other two call it, so crop rules live once.

The UI rule in `docs/code-style.md` and the architect role becomes "the UI uses the repositories in `data/`", still never entities or DAOs. Rejected: one repository spread over extension-function files, which hides which transaction owns what.

New in `Models.kt`: `SeedPacket`, `SeedAmount` (`Full`, `Some`, `Low`, `Empty`), `PacketDetails` (a packet plus the `HistoryEntry` list planted from it) and `CropSuggestion` (name plus packets on hand). `Planting` gains `seedPacketId`.

| Function | Does | Fails with |
| --- | --- | --- |
| `observePackets()` | Every packet with its crop name, used-up included | — |
| `observePacketDetails(id, today)` | A packet and what was planted from it, newest first | — (null once deleted) |
| `addPacket(draft): Long` | Creates the crop if new; canonical variety spelling | Bad input → `IllegalArgumentException` |
| `updatePacket(id, draft, renameVarietyEverywhere)` | Saves edits, optionally renaming the old variety across the crop in one transaction | Crop changed after planting from it → `PacketCropLockedException` |
| `setAmount(id, amount)` | One tap on the picker | — |
| `deletePacket(id)` | Unlinks planned and canceled plantings, then deletes | Planted from → `PacketPlantedFromException` |
| `varietyUsage(cropId, variety, exceptPacketId)` | Other packets and plantings on a variety, for the scope prompt | — |
| `packetsFor(cropName)` | That crop's packets not used up, newest year first | — |
| `claimAmountPrompt(id, today): Boolean` | True, and records today, if not asked today | — |
| `GardenRepository.plant` / `updatePlanting(..., seedPacketId)` | Saves the link; the argument is required, like notes | Another crop's packet → `IllegalArgumentException` |

"Planted from" is the History rule: not canceled, planted on or before today. Locked crop and planted-from are `IllegalStateException` subclasses, as today; the UI checks first only to show the design's message.

## Names: type-ahead and renames

**Type-ahead (#44).** Crop suggestions widen from crops used by a planting to crops used by a planting or a packet, each with packets on hand for the design's "2 packets" note. Variety suggestions take the union of the crop's plantings and packets, deduplicated by `CropNames.key`.

**Canonical spelling.** Crops already save as first spelled. Varieties now do too: "sungold" for a crop that has "Sungold" saves as "Sungold", in packets and plantings.

| Function | Does | Fails with |
| --- | --- | --- |
| `suggestCrops(prefix)` | Names plus packets on hand | — |
| `suggestVarieties(cropName, prefix)` | From plantings and packets | — |
| `renameCrop(cropId, name)` | Updates the one `crops` row; seeds, plantings and History follow | Another crop's key → `CropNameTakenException` |
| `renameVariety(cropId, from, to)` | Rewrites every planting (cleared and canceled too) and packet of the crop matching `from` | `to` is another variety → `VarietyNameTakenException` |

- **Renames compare keys.** A case-only change is allowed. Onto a different existing name is blocked, since that's a merge (backlog).
- **Edit packet's variety change** runs inside `updatePacket`. A variety that already exists for the crop just moves the packet. A new one prompts for scope only if `varietyUsage` finds other users of the old name.
- **Renames match in Kotlin, not SQL**, because SQLite's `lower()` folds only ASCII and `CropNames.key` folds Unicode. A crop has a few hundred rows at most.

## Seeds tab and app shell

**Shell.** `GardenTab` runs Seeds, Garden, History. The app still opens on Garden, back from the other tabs returns to Garden, and History's icon becomes the garden journal. Each tab keeps its state through the existing `SaveableStateHolder`.

**Still no navigation library.** Seeds adds one full-screen form and some sheets, which the per-tab saveable stack plus `BackHandler` already handles. Rejected: Navigation 3 now, which rewrites working navigation for nothing new.

**Package `ui/seeds/`.** `SeedsRoute`, `SeedsScreen`, `SeedsViewModel`, `SeedsUiState` (list, search, sheets) and `PacketFormRoute`, `PacketFormScreen`, `PacketFormViewModel` (add and edit). Shared in `ui/components/`: `SeedAmountPicker` (form, sheet, planting follow-up), `SeedAmountIcon` and `RenameDialog` (crop sheet, History details).

**Pure Kotlin with JVM tests:** `SeedList` groups by crop, then variety, newest year first; hides and counts used-up packets; searches crop and variety by key substring, used-up included. `SeedEstimate`: Some is half, Low a fifth, rounded, at least 1 unless Empty. `PacketAge`: "2024 · 2 years old". In memory, like History.

**History details becomes shared.** A planting row on the packet sheet opens it over the Seeds tab, as the map opens the notes editor; back returns to the sheet.

**Save and add another** keeps year and source in the form view model and resets the rest. The Add packet button floats above the tab bar and hides while the form is open.

## Planting from seeds

`PlantingForm` gains offered packets and the picked `seedPacketId`. When the crop settles on a known crop, the yard view model loads `packetsFor`; none means no "From your seeds" section. Picking a packet fills the variety; changing the crop, or the variety away from the packet's, clears the pick. Crop type-ahead becomes the design's dropdown with packet counts.

Editing a planting shows the same section with its link, so older plantings can be linked later; that never prompts. After a new planting saves with a packet and a date of today or earlier, `claimAmountPrompt` decides whether `Overlay.AmountLeft` opens at the packet's amount. Save calls `setAmount`; Skip closes. Claiming when shown means a skip counts, so eight carrot squares ask once.

## Map: zoom and adding a bed

All in `ui/yard/`, plus one Preferences flag.

**Zoom.** `ZoomControls` becomes one Fit all beds button; `canZoomOut` and the +/− strings go. `detectYardGestures` gains double-tap-and-drag: after a tap on open ground, a second touch within the system double-tap timeout and slop that moves vertically zooms about the first tap (down zooms in, up out). A still double tap does nothing. The drag-to-zoom factor is a pure, tested function. A first tap on a bed or tag acts at once.

**Press and hold open ground** (today a pan) enters `YardMode.Adding(placement, rowCount, columnCount)` when no bed is being edited: an outline centered on the pressed cell, drawn like the edit-mode outline and red when `YardGeometry` finds an overlap, plus the new Add a bed sheet. A drag starting on the outline moves it in whole feet, through the bed-drag path; elsewhere pans and pinches. Steppers resize it live from the top-left corner. Add calls `addBed` with the next default name; the bed is renamed later from its tray.

**The sheet is a fixed panel, not modal,** so the map above keeps taking drags. The map pans the outline into view above it. Back, or a tap outside outline and panel, cancels.

**Edge cases.** At 20 beds, holding ground shows the existing yard-full dialog. The empty yard's "Add your first bed" opens the same flow, centered. TalkBack gets a custom action, "Add a bed", that places the outline at the nearest open spot via `findOpenPlacement`.

**One-time tip.** A `hasSeenAddBedTip` Preferences flag through `GardenRepository`, like the welcome flag. It shows once whenever the yard has a bed and the flag is unset, so upgraders, who lose the Add button, see it too.

**Removed:** `AddBedButton`, the old `AddBedSheet` and `Overlay.AddBed`.

## Testing

| Layer | Kind | Covers |
| --- | --- | --- |
| Migration 3 → 4 | Robolectric, hand-built v3 database | All planting columns kept; `seedPacketId` null; v4 validates; foreign key enforced |
| `SeedRepository` | Robolectric, in-memory Room | New and existing crop; canonical variety; delete blocked when planted from, allowed with planned or canceled links (unlinked); crop lock; prompt once a day; another crop's packet rejected |
| `CropRepository` | Robolectric | Suggestions from either source, deduplicated; crop rename reaches History; case-only rename; rename onto existing blocked; variety rename hits cleared, canceled and packet rows only for its crop; Unicode case |
| `SeedList`, `SeedEstimate`, `PacketAge` | Plain JVM | Grouping, order, hidden count, used-up in search; each level, rounding, no count; this year, no year |
| Yard gestures | JVM for the zoom factor, Compose UI for the rest | Ground double-tap-drag zooms; bed taps instant; hold ground shows outline; hold bed still edits; outline snaps; overlap disables Add |
| View models | Robolectric | Search and sheets; Save and add another; packets offered and cleared; follow-up once, not for planned |
| Screens | Compose UI | Tab order with Garden first; add, edit, delete a packet; scope prompt; packet sheet to History details and back |

**Empty states:** no packets (empty state, not an empty list); every packet used up (hidden-count line, not the first-run state); no search match, also on an empty tab; a crop with no usable packets (no "From your seeds"); a packet with no count, year or variety; an empty yard (hold and the big button both open the outline; no tip); a full yard (hold shows the dialog).

## Build sequence

Six PRs into the feature branch, each its own build thread on the Lenovo, each leaving the app working and passing the local check. Seeds PRs go in order; the map PR can go whenever the Lenovo is free.

1. **Data layer v4.** Schema, migration and test, `SeedRepository`, the link on `plant` and `updatePlanting`, the repository split, glossary (Packet, Amount, Used up, Planted from), data decisions. No visible change.
2. **Names.** `CropRepository`: two-source type-ahead, canonical variety, renames. No visible change.
3. **Seeds tab.** Tab order and icon, list, search, used-up hiding, empty states, Add packet button, full-screen form with Save and add another. Edit without the rename prompt yet.
4. **Packet and crop sheets.** Amount on the sheet, planted-from list into shared History details, delete rules, crop rename, variety scope prompt, rename and packet row in History details.
5. **Planting from seeds.** "From your seeds", dropdown type-ahead (#44), the follow-up.
6. **Map gestures.** Fit all only, double-tap-and-drag, hold to add a bed, accessibility action, tip, Add button removed (#45).

PRs 3 to 6 each need designer sign-off from one set of screenshots. The feature merges to `main` in one PR with Justin's OK, after these docs move to `docs/shipped/`.

## Design gaps

The designer settles each in its build PR from the builder's screenshots; none changes the PRD.

| Gap | PR | Default until then |
| --- | --- | --- |
| Rename in History details, for crops and varieties without packets | 4 | A pencil by the crop and variety rows, opening `RenameDialog` |
| The packet a planting came from, in History details | 4 | A "Seeds" row, "Sungold · 2025", opening the packet sheet |
| Edit packet with a locked crop | 4 | Read-only crop, with "You've planted from this packet, so its crop stays. Rename the crop to fix a typo." |
| Seeds tab with every packet used up | 3 | Search box and the hidden-count line, no empty-state art |
| The one-time tip's copy and placement | 6 | Port from the design canvas |
