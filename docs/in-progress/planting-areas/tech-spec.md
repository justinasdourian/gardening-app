# Tech spec: Planting areas

Status: Approved 2026-12-18 · Owner: Justin · [Review doc](https://claude.ai/artifact/BKPteMohUC3ZTV3hKNxq1B)

Implements the [PRD](prd.md) and the approved [design](design/). Schema v5 to v6, built in 4 PRs on the feature branch.

## Summary

A planting stops pointing at one square and gets a rectangle (its *area*) inside its bed, in whole eighths of an inch, plus a sowing method: sown (no count) or planted (a count). Tapping a bed on the map opens a bed close-up: one finger draws, selects, moves and resizes; two fingers zoom and pan. The form gains "Sown or planted", remembered per crop, and "+ New packet". One row per planting, one History record, packet link, ready date, notes, clear and cancel rules all stay. Every existing planting becomes a one-foot planting in the same place.

Justin's product decisions are in the PRD and written into the sections below. Rotated plantings and describing a planting in words (Gemini Nano) are in the backlog.

## Units, snap, magnet

- Areas are in bed coordinates before rotation, like rows and columns today. Moving or turning a bed never touches its plantings.
- Unit: 1/8 inch as whole numbers, 96 per foot (10 ft = 960). Exact overlap checks and an exact migration. Rejected: decimal feet, whole inches.
- Snap: every edge lands on a whole unit. A hidden constant; changing it needs no migration.
- Magnet: an edge within reach of a neighbor's edge or the bed edge snaps flush. Reach is 3 in at the close-up's starting zoom and keeps that screen distance when zoomed in. Rejected: 3 in at every zoom (about 100 dp at full zoom). Tuned at the phone check.
- Minimum: 16 units (2 in) a side, in geometry and the repository.
- Readout in whole inches, width first: "28 × 44 in".

## Data model (v6)

`plantings`:
- Drops `rowIndex`, `columnIndex`, `activeMarker` and their unique index; a plain `bedId` index replaces it.
- Added: `areaLeft`, `areaTop`, `areaWidth`, `areaHeight` (int, not null); `sowing` (text, not null, `SOWN` or `PLANTED`, stored by name).
- Changed: `plantCount` nullable: null when sown, at least 1 when planted; the entity rejects anything else.

`crops` gains `sowing` (text, nullable): the method last saved for the crop. Rejected: reading the newest planting (every migrated planting is planted) and a separate preferences store (crop rows already follow renames).

Areas are columns, not a table (one area per planting for life; rejected: `areas` table, size history, polygons). Sowing is explicit, not "no count means sown".

Models: `Planting` swaps `row`/`column` for `area: BedArea` and gains `sowing: Sowing`, `plantCount: Int?`. Deleted: `BedSquare`, UI `Square`, `getSquareHistory` and the square DAO queries. `SquareOccupiedException` becomes `AreaOverlapException(plantingIds)`; `BedNotEmptyException` carries planting ids.

Glossary: drop *Square*; add *Area*, *Sowing*, *Sown*, *Planted*, *Close-up*; *Planting* = one crop in one area.

## Migration 5 to 6

Rebuild `plantings` (copy into `plantings_new` with `areaLeft = columnIndex * 96`, `areaTop = rowIndex * 96`, width and height 96, `sowing = 'PLANTED'`, count unchanged, swap, reindex) and `ALTER TABLE crops ADD COLUMN sowing TEXT`. Foreign key checks on; every row migrates, cleared, canceled and archived-bed ones included. The test builds v5 from `5.json` with active, planned, cleared and canceled plantings, with and without packets and notes, in a turned bed and an archived bed, and checks area, sowing, count, dates, notes, packet link and null crop sowing.

## Repository

- No overlap among active plantings in a bed (planned included; shared edges are fine), checked in one transaction that re-reads the bed. Interplanting later relaxes one check.
- Inside the bed, at least 2 in a side. Cleared plantings keep their last area.
- `plant(bedId, area, cropName, variety, sowing, plantCount, plantedDate, seedPacketId, notes)` also saves the sowing on the crop.
- `changeArea(plantingId, area)` moves or resizes an active or planned planting. No bed argument, so it stays in its bed. Keeps id, dates, notes, packet. Rejects cleared and canceled.
- `updatePlanting(...)` can switch sowing (to sown clears the count; to planted needs one) and saves it on the crop. It can't change the area.
- `CropRepository.rememberedSowing(cropName): Sowing?`, null for new or never-saved crops.
- History, packet links, the planted-from rule and ready dates are unchanged, minus the row and column sort.

## Geometry: `BedAreas`

Pure, in `data/`, JVM-tested, in bed units; the UI converts pixels, reach and the 48 dp target at the current zoom. Replaces the square math in `YardGeometry`.

| Function | Does |
| --- | --- |
| `overlaps`, `fits` | Overlap (shared edges don't count), inside the bed |
| `draw(anchor, finger, bed, others, reach)` | Snapped, magnetized rectangle from finger-down to finger, clamped to the bed, stopping at a neighbor by trimming the side that keeps more area. Null under the minimum or when the anchor is in a planting |
| `spotAt(point, bed, others, reach)` | Quick-tap planting: 12 × 12 in centered on the tap, shifted inside, trimmed from neighbors. Null if under 2 in fits |
| `firstOpenSpot(bed, others)` | First fully open whole foot in reading order, for TalkBack |
| `move(area, delta, bed, others, reach)` | Keeps size, stays in the bed, slides along neighbors, each axis alone |
| `resize(area, edge, to, bed, others, reach)` | One edge, stopping at the minimum, the bed edge and neighbors |
| `hit(point, areas, target)` | The planting under the point wins; else the nearest whose target (at least 48 dp a side) holds it. Handles too |
| `toView`, `toBed` | Bed units to the bed as drawn (turned like the map) and back |

## Garden map

- Plantings draw as their areas with the shared art; small zooms show fewer labels.
- Tapping a bed opens its close-up. Press and hold still moves it; bed editing is unchanged. The map no longer plants.
- `YardViewModel` drops the planting overlays; they move with `PlantingEditor` to the close-up, as do the crop arrival and departure animations (keyed by planting id).
- "Show plantings" keeps highlight mode, outlining areas; tapping that bed opens the close-up. Edit tray counts count plantings.

## Bed close-up

- New package `ui/bed/`: `BedRoute`, `BedScreen`, `BedViewModel`, `BedUiState`. `PlantingEditor` moves to `ui/planting/`. The garden tab shows the map or the close-up from a saveable open-bed id; back returns to the map with its zoom. The tab bar hides. Rejected: Navigation Compose, and a map mode (yard files near 300 lines).
- Header: back arrow, bed name, "4 × 8 ft". The bed is drawn turned as on the map.
- Opens fitted. Two fingers pinch (up to one foot across the screen width, never below the fit) and pan, kept on screen. No double-tap zoom. A second finger cancels one-finger actions.
- One finger, in order: drag a selected planting's handle resizes; drag the selected planting moves it; tap a planting selects it; tap open ground adds a one-foot planting (`spotAt`) and opens the form, or does nothing if none fits; drag from open ground draws with the size readout above, release opens the form; drag from an unselected planting does nothing.
- The live rectangle is UI state. Release saves with `changeArea` or opens the form. On failure the planting snaps back with a snackbar.
- Selected: outline, four edge handles, a tray with crop and variety, date line, size, Details, Clear (Cancel plan when planned), Close. Details opens today's details sheet. The view pans the planting above the tray, and above the form.
- Form Cancel drops the new rectangle; Save plants and shows "Bean added."
- Empty bed: open ground only, no hint text. Full bed: open-ground taps and drags do nothing.

## How plantings look

`PlantingArt` in `ui/components/` draws for map and close-up, with the existing crop colors and `drawWithCache`.
- Sown: crop wash, seed-dot texture seeded by planting id, crop icon in a dot-free circle in the middle.
- Planted: pale wash, one wash circle per plant in an even grid fit to the area; icons 62% of a cell, up to 72 dp. One plant fills the area up to 72 dp. Under 18 dp: one icon in the middle, a dot per other plant.
- Planned: dashed, as today.
- Labels: "Crop Variety" (crop 500, variety 400 Plum Gray) on a dot-free strip of the wash, top left inside; else crop alone; else none. Measured with real text at the phone's font size.
- `PlantLayout` and `LabelFit` are pure and JVM-tested.

## Planting form

- Fields: Crop, From your seeds (optional), Variety, Sown or planted, Plants (planted only), Planted date, Notes. New: "What's going in here?" over "Bed 2 · 28 × 44 in". Editing keeps "Edit planting" and can't change the area.
- Sown or planted: segmented control, preselected from the crop's memory; otherwise neither picked and Save is off until one is. A crop change re-applies memory only if the control is untouched. Saving (plant or edit) writes it to the crop.
- From your seeds: one packet; a picked packet shows alone with a clear button; clearing brings back the list and "+ New packet", which is hidden while one is picked. The section shows once a crop is entered, even with no packets (then just the chip). "+ New packet" opens today's Add a packet full screen with the crop filled; Save returns with it picked and its variety filled, Close returns unchanged. Form state lives in the view model. No scanning from here. The old packet hint goes. The amount-left follow-up is unchanged.
- Details sheet shows "Sown" and hides Plants for a sown planting; packet planted-from rows say "Sown May 3".

## Accessibility

- Each planting gets an invisible node: "Bean, Provider, Sown May 3, 28 by 44 inches"; activating selects. A selected planting has Move up/down/left/right and Narrower/Wider/Shorter/Longer actions, one inch each, through `BedAreas`. Handles are hidden from TalkBack.
- Open ground is one node, "Open ground", with "Add a 1-foot planting" (`firstOpenSpot`). Map beds say "Open Bed 2".
- At 2x font labels fall back sooner, and the tray and form scroll.

## Testing

| Layer | Tests |
| --- | --- |
| Migration | As above |
| `BedAreas` | Shared edges; bounds; snap; magnet within reach only; 2 in minimum; draw stops at a neighbor, trims the side keeping more; quick tap near an edge, a neighbor, no room; first open spot; move slides; resize minimum; hit order and 48 dp; turned beds round-trip |
| `PlantLayout`, `LabelFit` | 1, 2, 6, 40 plants in wide and tall areas; 18 dp dot switch; label fallbacks |
| Repository | Overlap incl. planned vs growing; out of bed; under 2 in; `changeArea` keeps fields, rejects cleared and canceled; sowing and count invariant; switch to sown clears count; crop sowing saved on plant and switch; `rememberedSowing` null for new crop; bed removal ids |
| `BedViewModel` | Tap opens form with 1-ft area; draw opens with drawn size; Cancel; "Bean added."; select opens tray; failed move snaps back; preselect, none for new crop, Save off until picked; New packet returns picked; clearing restores list |
| Compose UI | Bed tap opens close-up, back returns; drag draws; tap shows tray; TalkBack actions; 2x font form |
| Empty states | Empty bed, full bed, crop with no packets, planting too small for a label, one-plant planting |

Previews for every new composable; rerun new tests several times before pushing.

## Strings

Copywriter-reviewed; the full table with keys, text and plural forms is in the review doc, and each build PR adds its own rows. "Planting" replaces "spot" in every string that says spot. Key new copy: "What’s going in here?", "Sown or planted", "From your seeds (optional)", "New packet", "%1$s added.", "Open ground", "Add a 1-foot planting", tray lines "Sown %1$s" and "Planted %1$s · %2$,d plants", and "Plantings can’t overlap. Move it to open ground, or make it smaller." `form_from_seeds_hint` is removed, and the design source’s instructional lines are not built.

`docs/voice.md`: the spot/square row becomes *planting*; the plant/sow row becomes *sown, planted* (plant stays the everyday verb); Principles swaps *spot* for *planting* and adds *open ground*.

## Build sequence

Paths are under `app/src/main/java/com/gardeningapp/` unless rooted elsewhere; sizes exclude tests and schema.

1. **Data v6 and geometry (~1,400).** No visible change: one-foot rectangles on the map; tapping an empty foot still plants. Creates `data/BedArea.kt`, `BedAreas.kt`, `Sowing.kt`, `Migration5To6.kt`, schema `6.json`. Changes `data/entity/PlantingEntity.kt`, `CropEntity.kt`, `data/GardenDatabase.kt`, `GardenRepository.kt`, `CropRepository.kt`, `Models.kt`, `data/dao/PlantingDao.kt`, `CropDao.kt`, `data/YardGeometry.kt`, and to compile `ui/yard/YardUiState.kt`, `YardHit.kt`, `YardBedDrawing.kt`, `PlantingEditor.kt`, `SquareChanges.kt`, `SquareMotion.kt`, `ui/planting/PlantingForm.kt`. Deletes `data/BedSquare.kt`, `ui/planting/Square.kt`. Docs: glossary, `docs/decisions/data.md`, `screens.md`, and the design entry in `design.md`.
2. **Close-up and the new look (~1,600).** Close-up with zoom and pan, new art, tap for a one-foot planting, select and tray; no drawing. Creates `ui/bed/BedRoute.kt`, `BedScreen.kt`, `BedViewModel.kt`, `BedUiState.kt`, `BedOverlay.kt`, `BedCanvas.kt`, `BedViewport.kt`, `SelectedPlantingTray.kt`, `ui/components/PlantingArt.kt`, `PlantLayout.kt`, `LabelFit.kt`. Moves `PlantingEditor.kt` to `ui/planting/` and crop motion files to `ui/bed/`. Changes `MainActivity.kt`, `ui/yard/YardViewModel.kt`, `YardScreen.kt`, `YardOverlay.kt`, `Overlay.kt`, `YardMapGestures.kt`, `YardHit.kt`, `YardBedDrawing.kt`, `YardUiState.kt`, `strings.xml`.
3. **Planting form (~1,200).** Sowing, memory, one packet and New packet, sown on details and packet rows. Creates `ui/planting/SowingField.kt`. Changes `ui/planting/PlantingForm.kt`, `PlantingFormSheet.kt`, `FromYourSeeds.kt`, `PlantingDetailsSheet.kt`, `PlantingEditor.kt`, `ui/bed/BedViewModel.kt`, `BedOverlay.kt`, `BedScreen.kt`, `ui/seeds/PacketSheet.kt`, `strings.xml`.
4. **Drawing, moving, resizing, release (~1,500).** Creates `ui/bed/BedGestures.kt`, `DraftOutline.kt`, `SizeReadout.kt`, `SelectionHandles.kt`, `BedAccessibility.kt`. Changes `ui/bed/BedViewModel.kt`, `BedUiState.kt`, `BedCanvas.kt`, `BedScreen.kt`, `strings.xml`, `README.md`, `docs/voice.md`, `docs/decisions/identity.md`; drafts release notes.

Then: phone check (default and 2x font, from a copy of current release data), designer sign-off, docs to `docs/shipped/<feature>/`, one merge to `main` with Justin's OK. The architect reviews PR 1 after it merges.

## Design gaps

Designer settles at sign-off; defaults: turned beds drawn turned (PR 2); label top left, 4 dp in (2); selected planting panned above the tray (2); tray line "Sown May 3" / "Planted May 3 · 6 plants" (2); no scanning from Add a packet in the form (3); magnet reach as above (4); drag from an unselected planting does nothing (4).

## Later: describing a planting in words

Backlogged on the condition that this build leaves room (Justin, 2026-12-18). It does: every detail a sentence gives is a form field, the form opens from a `PlantingForm` value (a model can hand over a draft for review, like scanning), and `BedAreas` can fit "left side" into open ground. No model code now.
