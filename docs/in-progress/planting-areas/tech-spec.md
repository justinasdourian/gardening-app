# Tech spec: Planting areas

Status: Approved 2026-12-18, redesign approved 2026-12-21 · Owner: Justin · [Review doc](https://claude.ai/artifact/BKPteMohUC3ZTV3hKNxq1B)

Implements the [PRD](prd.md) and the approved [design](design/). Schema v5 to v6. PRs 1 to 4 are merged into the feature branch; PRs 5 and 6 build the redesign, with no further schema change.

## Summary

A planting stops pointing at one square and gets a rectangle (its *area*) inside its bed, in whole eighths of an inch, plus a sowing method: sown (no count) or planted (a count). Everything happens on the garden map, which zooms in until one foot fills the screen width: tap open ground to place a planting, drag handles to size it, hold a planting to move it, into another bed included. The form gains "Sown or planted", remembered per crop, and "+ New packet". One row per planting, one History record, packet link, ready date, notes, clear and cancel rules all stay. Every existing planting becomes a one-foot planting in the same place.

Justin's product decisions are in the PRD and written into the sections below. Rotated plantings and describing a planting in words (Gemini Nano) are in the backlog.

## Units, snap, magnet

- Areas are in bed coordinates before rotation, like rows and columns today. Moving or turning a bed never touches its plantings. A planting moved to a bed turned differently keeps its shape on the map, so width and height swap when the turn differs by a quarter.
- Unit: 1/8 inch as whole numbers, 96 per foot (10 ft = 960). Exact overlap checks and an exact migration. Rejected: decimal feet, whole inches.
- Snap: every edge lands on a whole unit. A hidden constant; changing it needs no migration.
- Magnet: an edge within 18 dp on screen of a neighbor's edge or the bed edge snaps flush, at every zoom. Rejected: a fixed distance in inches, a wide dead zone when zoomed in. Tuned at the phone check.
- Minimum: 16 units (2 in) a side, in geometry and the repository.
- Readout in whole inches, width first: "28 × 44 in".

## Data model and migration (built in PR 1)

Schema v6 is merged and the redesign doesn't change it. `plantings` has `areaLeft`, `areaTop`, `areaWidth`, `areaHeight` and `sowing` in place of the row and column; `plantCount` is null when sown and at least 1 when planted. `crops.sowing` is the method last saved for the crop. `Migration5To6` turns every row into a one-foot planted area. Reasons and rejected options are in [decisions](../../decisions/planting-areas.md); the full tables and migration test are in the review doc.

## Repository

- No overlap among active plantings in a bed (planned included; shared edges are fine), checked in one transaction that re-reads the bed. Interplanting later relaxes one check.
- Inside the bed, at least 2 in a side. Cleared plantings keep their last area.
- `plant(bedId, area, cropName, variety, sowing, plantCount, plantedDate, seedPacketId, notes)` also saves the sowing on the crop.
- `changeArea(plantingId, bedId, area)` (PR 6 adds `bedId`) moves or resizes an active or planned planting, in its bed or another active bed. One transaction checks bounds, size and overlap against the target bed, leaving out the planting itself, then writes bed and area together. Keeps id, dates, notes, sowing, packet. Rejects cleared and canceled plantings and archived beds. Rejected: clear and re-plant, which splits one History record in two.
- `updatePlanting(...)` can switch sowing and saves it on the crop, but can't change the area.
- History shows the bed a planting is in now, or was cleared from; past beds aren't kept. Packet links, the planted-from rule and ready dates are unchanged, minus the row and column sort.

## Geometry: `BedAreas`

Pure, in `data/`, JVM-tested, in bed units; the UI converts pixels, reach and the 48 dp target at the current zoom. PR 5 deletes `draw` and `move`; PR 6 adds `lift` and `firstFit`.

| Function | Does |
| --- | --- |
| `overlaps`, `fits` | Overlap (shared edges don't count), inside the bed |
| `spotAt(point, bed, others, reach)` | Quick-tap planting: 12 × 12 in centered on the tap, shifted inside, trimmed from neighbors, then magnetized. Null if under 2 in fits |
| `firstOpenSpot(bed, others)` | First fully open whole foot in reading order, for TalkBack |
| `lift(area, at, bed, others, reach)` | A lifted planting at a new position: same size, held inside the bed, pulled flush. Returns the area and whether it fits; never slides around neighbors |
| `firstFit(width, height, bed, others)` | First open place a rectangle fits, in reading order on a 1 in step, for TalkBack moves to another bed |
| `resize(area, edge, to, bed, others, reach)` | One edge, stopping at the minimum, the bed edge and neighbors |
| `hit(point, areas, target)` | The planting under the point wins; else the nearest whose target (at least 48 dp a side) holds it. Handles too |
| `toView`, `toBed` | Bed units to the bed as drawn (turned like the map) and back |

## Garden map

The `ui/bed` close-up is deleted; its surviving parts move to `ui/yard`.

**Zoom.** Maximum is one foot across the map's width (today 72 dp a foot). Fitting a bed is a shortcut, never a cap: pinching always continues to the maximum. The minimum and the zoom gestures are today's; no double-tap zoom. Tapping a bed while a foot is under 28 dp fits that bed instead of planting or selecting. Tapping a bed's name fits it at any zoom. Both animate over 320 ms, or jump with reduced motion.

**Touches,** in order, in the one detector `YardGestures`:

1. Drag from a handle of the selected or new planting: resize. A handle reaches 24 dp, but at most a third of the planting inward.
2. Drag from inside the selected or new planting: lift it at once.
3. Hold any planting: select and lift it in one motion.
4. Hold a bed name: the bed edit tray. While it's open, dragging the bed moves it, as today.
5. Hold bare yard: add a bed, as today. Hold open ground in a bed: nothing.
6. Tap a bed name: zoom to it. Tap a planting: select it. Tap open ground: new planting from `spotAt`, or nothing if none fits. Tap bare yard: drop the selection or new planting.
7. Any other drag pans. A second finger cancels a one-finger action and pinches.

**New planting.** Outline, four handles, size readout, and a tray: "New planting", "Bed 2 · 12 × 12 in", Cancel, Next. Resize or lift it before Next, which opens the form. Form Cancel returns to the outlined area; Save plants and shows "Bean added." The area is view model state.

**Selected.** Outline, handles and today's tray: crop and variety, date line, size, Details, Clear (Cancel plan when planned), Close. The view pans the planting above the tray and the form.

**Lifting (PR 6).** The planting draws above everything, follows the finger anywhere and leaves a dashed ghost. The bed under its center is the target; `lift` keeps it inside and flush. Red tint over a planting, bare yard or a bed too small. The readout adds the bed name in another bed: "Bed 3 · 20 × 14 in". Within 32 dp of the edge the map scrolls. A drop that fits saves with `changeArea`; otherwise it slides back in 300 ms, with the overlap snackbar only over a planting. A new planting's lift only moves its outline.

**State.** The live rectangle is UI state; the repository hears the result on release. A failed save puts the planting back with a snackbar. `YardMode` gains `PlantingSelected(plantingId)` and `NewPlanting(bedId, area)`. `YardViewModel` hosts `PlantingEditor` and a small `PlantingMover` for `changeArea` saves, split like `BedEditor`.

**Back gesture.** While a planting is selected, new or lifted, exclude a 200 dp band of both edges centered on it (`exclusionBand`).

**Also.** Crop motion plays on the map. "Show plantings" outlines plantings and tapping one selects it. Empty yard: today's welcome. Empty bed: open ground, no hint. Full bed: open-ground taps do nothing.

## How plantings look

`PlantingArt` draws the label first, then lays plants out below it. Off-screen plantings aren't drawn. `LabelFit`, `PlantLayout` and `SeedDots` are pure and JVM-tested.

- **Labels** always run across: 12 sp, 4 dp padding, crop 500, variety 400 Plum Gray, on a dot-free strip of the wash. In order: no label if the crop doesn't fit or there's no room for a line (icon only); "Crop Variety" on one line; crop over variety if there's room for two lines plus 14 dp; else crop, then variety on one line. A variety too long is cut with "…", keeping at least 3 characters or left out. The crop is never cut.
- **Planted:** pale wash; columns chosen to make the shortest cell side longest, cells stretched to width/columns by height/rows, a short last row centered. A wash circle and icon per plant, 62% of the shorter cell side, up to 72 dp. Under 18 dp with several plants: one icon in the middle (14 to 40 dp) and a dot per other plant.
- **Sown:** wash, seed dots, middle icon at 60% of the shorter side up to 48 dp in a dot-free circle, none under 16 dp.
- **Seed dots** belong to the bed: one per half-inch cell in bed coordinates, placed in the cell's middle 70% by a hash of bed id and cell. Resizing uncovers or hides dots and never stretches them. When half an inch is under 6 dp, a hash-chosen share stays, falling with the square of the zoom. Rejected: seeding by planting id.
- **Planned:** dashed outline on soil; one dashed icon per plant, or one in the middle when sown.

## Planting form

- Fields: Crop, From your seeds (optional), Variety, Sown or planted, Plants (planted only), Planted date, Notes. New: "What's going in here?" over "Bed 2 · 28 × 44 in". Editing keeps "Edit planting" and can't change the area.
- Crop list: while Crop has focus, every crop used on a planting or packet, by name, with packets on hand. Scrolls, 5.5 rows (3.5 at 2x). Typing matches the start of any word (`CropNames.matchesWordStart` over `CropRepository.allCrops()`, in memory). The packet form gets the same list. Variety suggestions keep their limit of 5.
- Built in PR 3 and unchanged: the Sown or planted control with its per-crop memory (Save stays off until one is picked), one packet with a clear button, and "+ New packet" opening today's Add a packet.
- Details sheet shows "Sown" and hides Plants for a sown planting; packet planted-from rows say "Sown May 3".

## Accessibility

- Each on-screen planting gets a node, "Bean, Provider, Sown May 3, 28 by 44 inches"; activating selects. Under 28 dp a foot there are none, and the bed's action is "Zoom to Bed 2".
- A selected planting has Move up/down/left/right and Narrower/Wider/Shorter/Longer, one inch each, and (PR 6) "Move to Bed 3" for each other bed where `firstFit` finds room. Inch moves use `lift` with no magnet, and don't apply where it doesn't fit. Handles are hidden from TalkBack.
- Each bed has an "Open ground" node with "Add a 1-foot planting" (`firstOpenSpot`), which opens the New planting tray. A bed name says "Zoom to Bed 2", and "Edit Bed 2" on long press.
- At 2x font labels fall back sooner, and trays, crop list and form scroll.

## Testing

| Layer | Tests |
| --- | --- |
| `BedAreas` | Tap near an edge, a neighbor, no room; `lift` keeps size, pulls flush, reports no fit without sliding; `firstFit`; resize limits; hit order and 48 dp; turned beds round-trip and swap sides |
| Look | Four plants in a long thin area reach both ends; 1, 2, 6, 40 plants; 18 dp switch; every label fallback; same cell, same dot; equal density in small and large areas; thinning |
| Repository | `changeArea` within and across beds keeps every field; overlap against the target bed only; rejects archived bed, out of bounds, under 2 in, cleared, canceled; planned plantings move; History bed; all crops listed; "bean" finds "Pole bean" |
| `YardViewModel` | Tap opens the tray with a 1-ft area; Next; form Cancel returns; Save; select; failed save puts back; name tap zooms, name hold edits |
| Compose UI | Pinch past fit-bed to one foot across the screen; place and Next; lift into another bed; drop over a planting slides back; TalkBack actions; crop list at 2x |
| Empty states | Empty yard, empty bed, full bed, no crops yet, too small for a label, one plant |

Previews for every new composable; rerun new tests several times before pushing.

## Strings

Copywriter-reviewed; the full table with keys, text and plural forms is in the review doc, and each build PR adds its own rows. "Planting" replaces "spot" in every string that says spot. Key new copy: "What’s going in here?", "Sown or planted", "From your seeds (optional)", "New packet", "%1$s added.", "Open ground", "Add a 1-foot planting", "New planting", "Next", "Zoom to %1$s", "Edit %1$s", "Move to %1$s", tray lines "Sown %1$s" and "Planted %1$s · %2$,d plants", and "Plantings can’t overlap. Move it to open ground, or make it smaller." The design source’s instructional lines are not built.

`docs/voice.md` changes (*planting* for spot, *sown* and *planted*, *open ground*) are in the review doc and land in PR 6.

## Build sequence

Paths are under `app/src/main/java/com/gardeningapp/` unless rooted elsewhere; sizes exclude tests. PRs 1 to 4 are merged (#91 to #94).

### PR 5: One zoomable map (~1,600 lines)

Everything in the spec except lifting, moves between beds and the crop list. Plantings can't move in this PR, so the TalkBack move actions wait for PR 6.

- From `claude/planting-areas-phone-fixes` (c60f578), keep `exclusionBand`, `details_sown_on` ("Sown May 3" on details) and planned icons per plant, with their tests. Leave the `draw` snap and `isClear`. Delete that branch after merging.
- Delete in `ui/bed/`: `BedRoute`, `BedScreen`, `BedViewModel`, `BedUiState`, `BedViewport`, `BedCanvas`, `BedGestures`, `DraftOutline`; fold `BedOverlay` into `YardOverlay`; drop the open-bed id in `ui/app/`, and `BedAreas.draw` and `move`.
- Move to `ui/yard/`: `SelectionHandles`, `SizeReadout`, `SelectedPlantingTray`, `AreaDrag` (resize only), `PlantingMotion`, `DepartingCrop`, `PlantingChanges`, `BedAccessibility` (as `PlantingAccessibility`).
- Create `ui/yard/NewPlantingTray.kt`, `PlantingMover.kt` (resize saves), `ui/components/SeedDots.kt`.
- Docs: glossary, `docs/decisions/screens.md`, `planting-areas.md`.
- Traps: yard files are near 300 lines, so split first; one gesture detector only; Android caps gesture exclusion at 200 dp per edge; compute dots for on-screen cells per draw, not cached across zooms.

### PR 6: Lift, move between beds, crop list, release (~1,300 lines)

`changeArea` with a bed, `BedAreas.lift` and `firstFit`, `allCrops`, `matchesWordStart`, `CropDao.suggest` removed. Create `ui/yard/LiftedPlanting.kt`. Change the yard gestures, `PlantingMover`, `PlantingAccessibility`, `CropDropdownField`, `PlantingEditor`, `ui/seeds/PacketFormViewModel.kt`. Docs: `planting-areas.md` and `identity.md` decisions, `docs/voice.md`, README, release notes draft. The architect reviews it after it merges, for `data/`.

### After PR 6

Phone check (default and 2x font, from a copy of current release data), designer sign-off, docs to `docs/shipped/<feature>/`, one merge to `main` with Justin's OK.

## Design gaps

Designer settles at sign-off; defaults: zoom to bed leaves 32 dp each side and room for a tray (PR 5); standard long-press haptic on lift (6); map scrolls 8 dp a frame at the edge (6); no scanning from Add a packet in the form.

## Later: describing a planting in words

Backlogged, and this build leaves room for it: every detail is a form field, and the form opens from a `PlantingForm` value, so a model can hand over a draft for review.
