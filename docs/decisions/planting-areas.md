# Planting area decisions

The data layer behind planting areas and sowing (schema v6). Newest first. Each entry records what we decided and why, so we don't relitigate it. Other data decisions are in [data.md](data.md). Other areas: [decisions index](README.md).

## 2026-12-21: Lifting, moves between beds and the crop list

Implements PR 6 of the [planting areas tech spec](../in-progress/planting-areas/tech-spec.md).

**A lifted planting passes over others instead of sliding around them.** While held it isn't counted as in any bed: it follows the finger, draws red where it can't go, and drops only where it fits, else slides home. Rejected: stopping at neighbors, which traps a planting behind a row. It also covers moves between beds, which a slide could never reach.

**A move is one write.** `changeArea` takes the bed and writes it with the area, after checking the target bed. The planting keeps its id, so History still shows one record. Rejected: clearing and planting again.

**The lift works in the bed as drawn.** `BedAreas.lift` and `firstFit` run in the target bed's view coordinates and the result is turned back, so a planting keeps its shape on the map when it moves into a bed turned differently.

**The crop list is filtered in memory.** Each form reads every crop once and matches word starts, ignoring case and accents. Rejected: a query per keystroke, for a catalog of a few dozen crops.

## 2026-12-21: Plantings on the one map

Implements PR 5 of the [planting areas tech spec](../in-progress/planting-areas/tech-spec.md). It replaces the close-up, drawing by dragging and one-finger moving from the two 2026-12-19 entries below.

**One detector decides every touch.** A handle of the selected or new planting resizes; else a touch inside a bed being edited drags it; else a hold selects a planting, edits a bed by its name or starts a new bed on bare yard; else a tap acts and a drag pans. A second finger drops a resize and pinches. A drag inside the selected planting lifts it (see the entry above).

**One foot across the screen is the only zoom limit.** Framing the beds still stops at 72 dp a foot, so a small garden doesn't open huge, but the pinch goes past it, and zooming to a bed ignores it. Rejected: one cap for both, which made the fit a limit on pinching.

**Below 28 dp a foot, a bed is one target.** A tap zooms to it, screen readers get "Zoom to" instead of the plantings, and no open-ground node is offered. Holding a planting still selects it.

**The label is placed first, plants go below it.** The label gets its own strip the width of the area, so plants and dots never run under the words.

**Seed dots are pinned to the bed, not the planting.** A dot's place comes from a hash of the bed and the half-inch cell, so resizing only uncovers or hides dots. Only cells on screen are computed, and small cells are thinned with the square of the zoom. Rejected: the hash of the planting id from PR 2, which reshuffled dots as a planting grew.

## 2026-12-19: Drawing, moving and resizing

Implements PR 4 of the [planting areas tech spec](../in-progress/planting-areas/tech-spec.md).

**The live rectangle is UI state; the repository hears only the result.** A drag shows its rectangle from `BedAreas` on every move and saves once, on lift, with `changeArea`. A failed save snaps the planting back with a message. The view model holds the new area on screen until the plantings list catches up, so a saved move never jumps back first.

**A planting's handles never take its middle.** A handle reaches a 48 dp target around the middle of a side, but never further in or along than a third of the planting, so a small planting can still be moved by its middle and corners. Rejected: handles that always win, which made a one-foot planting at the fit zoom impossible to move.

**A drag from an unselected planting does nothing,** and a second finger drops any drag. Rejected: dragging a planting to select and move it in one go, which made panning near plantings a gamble.

**Screen-reader moves are one inch and use the same rules.** Move up, down, left and right follow the bed as drawn; Narrower, Wider, Shorter and Longer follow the size the planting reads out, in bed coordinates. Both go through `BedAreas` and `changeArea` with no magnet.

## 2026-12-18: Planting areas data layer (schema v6)

Implements PR 1 of the [planting areas tech spec](../in-progress/planting-areas/tech-spec.md).

**An area is four columns on the planting, in 1/8 inch units.** `areaLeft`, `areaTop`, `areaWidth` and `areaHeight` are whole numbers, 96 to the foot, in bed coordinates before rotation like the row and column they replace. Whole units keep overlap checks exact and the migration lossless. Rejected: decimal feet (rounding), whole inches (too coarse for an even grid of plants), an `areas` table with size history or polygons (one area per planting for life).

**Sowing is explicit.** `plantings.sowing` is `SOWN` or `PLANTED`, stored by name; `plantCount` is null when sown and at least 1 when planted, and the entity rejects anything else. Rejected: reading "no count" as sown, which can't tell an unfilled form from a sowing. `crops.sowing` (nullable) remembers the method last saved for the crop, so the form can preselect it. Rejected: reading the newest planting (every migrated planting is planted) and a separate preferences store (crop rows already follow renames). Editing a planting to sown drops its count; the repository does it so no caller can leave a count behind.

**Overlap is a repository rule, not an index.** The unique index on `activeMarker` guarded one planting per square; with rectangles no index can, so `plant` and `changeArea` re-read the bed's active plantings in one transaction and throw `AreaOverlapException` carrying the ids in the way. Planned plantings count, since they claim their ground; shared edges don't. `activeMarker` is gone with its index; a plain `bedId` index replaces it. Interplanting would later relax this one check.

**Migration 5 to 6 rebuilds `plantings`.** SQLite can't drop columns or an index in place, so it copies every row (cleared, canceled and archived-bed ones too) into `plantings_new` as a one-foot area at `column * 96`, `row * 96` and marks it `PLANTED` with its count, then swaps and reindexes. Nothing is dropped on the way out, and `fallbackToDestructiveMigration` stays banned.

**The edge math is pure, in `BedAreas`.** Snap is one unit and a hidden constant. The magnet's reach, a distance in bed units, comes from the UI so it can keep a screen distance at any zoom. The minimum side is 16 units (2 in), in the geometry and the repository.

## 2026-12-19: The bed close-up and how plantings look

Implements PR 2 of the [planting areas tech spec](../in-progress/planting-areas/tech-spec.md): tap a bed, zoom and pan it, tap a planting for its tray, tap open ground for a one-foot planting. Drawing, moving and resizing are PR 4.

**One finger never pans; two fingers zoom and pan.** The close-up's one-finger gestures are reserved for drawing and moving plantings, so a pinch is the only way to move the view. It opens fitted, zooms to one foot across the screen width and never below the fit, and keeps the bed on screen. Rejected: double-tap zoom, which would delay every tap.

**The magnet's reach keeps its screen distance.** It is 3 in at the fit and shrinks in bed units as the zoom grows, so it never reaches 100 dp at full zoom. Tuned at the phone check.

**Planting art is drawn from pure layouts.** `PlantLayout` (an even grid of plant centers, the largest cell that fits) and `LabelFit` (crop and variety, crop alone, or nothing) are plain JVM code; `PlantingArt` only draws. Sown plantings get seed dots from a hash of the planting id, so they hold still between frames. The tray and the screen reader's node share one description of a planting.

**Planting editing moved with the screen.** `PlantingEditor` and its overlay types live in `ui/planting/`, and the yard no longer holds any planting state; crop arrival and departure animate in the close-up, keyed by planting id.
