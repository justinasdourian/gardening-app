# Multi-bed tech spec

Status: Approved · Owner: Justin · Last updated: 2026-12-05

## Summary

The yard map ships as one screen drawn over a schema v2 that adds a yard position, a rotation and an archived date to each bed. The repository enforces every PRD limit (size, 20 active beds, no overlap, removal only when empty) in a transaction, and a small pure-Kotlin geometry module does all coordinate math so it can be unit tested without Android.

This spec implements the approved [Multi-bed PRD](prd-multi-bed.md) and the approved [yard map design](https://claude.ai/artifact/1pNL5NboT1FY8zqX7oVaDE) (repo source: [design/yard-map](design/yard-map/Main.dc.html)). Engineering decisions here go into `docs/decisions.md` in the first build PR.

## Data model

Schema goes to version 2. Only `beds` changes; `crops` and `plantings` keep their v1 shape, and squares keep their bed-local row and column.

| Column | Type | Meaning |
| --- | --- | --- |
| `yardX`, `yardY` | Int, not null | Top-left corner of the bed's footprint on the yard grid, in feet. May be negative. |
| `quarterTurns` | Int, not null, 0 to 3 | Clockwise 90° turns from the bed's unrotated layout. |
| `archivedDate` | Text date, null | When the bed was removed. Null means the bed is on the map. |

**Archive, not a flag.** A date costs nothing extra and tells future rotation and yield features when a bed left the yard. "Active bed" means `archivedDate` is null, matching how plantings use `removedDate`.

**Entity guards.** `BedEntity` rejects sizes outside 1 to 10, `quarterTurns` outside 0 to 3, and coordinates outside ±1,000 ft in its `init`, the same way `PlantingEntity` guards its marker. The bound has no product meaning; it keeps footprint math far from Int overflow and catches garbage values.

**Fresh start.** `Migration(1, 2)` deletes every planting, crop and bed, then drops and recreates `beds` with the v2 columns. That honors the PRD's discard rule and still works on any phone that has a v1 install, which `fallbackToDestructiveMigration` (banned in our decisions log) would also do, but less explicitly. `getOrCreateDefaultBed` and the default-bed constants go away, so a new install starts with an empty yard.

**Unchanged.** RESTRICT foreign keys still make it impossible to delete a bed that has any planting row, which is the database backstop for "archive, don't delete, when there's history."

## Coordinates and geometry

The yard is an unbounded grid of one-foot cells: x grows right, y grows down, matching Compose. A bed's footprint is a rectangle of whole cells, so every check is integer math with no floating point.

**Footprint.** Unrotated, a bed is `columnCount` wide and `rowCount` tall (an 8-row by 4-column bed stands upright, as v1 drew it). Odd `quarterTurns` swap width and height. The footprint is `x in yardX until yardX + width`, `y in yardY until yardY + height`.

**Squares on the yard.** Rotation moves where a square draws, never its stored row and column, so history stays put. With R rows and C columns:

| quarterTurns | Square (row, column) lands at yard cell |
| --- | --- |
| 0 | (yardX + column, yardY + row) |
| 1 (90° clockwise) | (yardX + R − 1 − row, yardY + column) |
| 2 | (yardX + C − 1 − column, yardY + R − 1 − row) |
| 3 | (yardX + row, yardY + C − 1 − column) |

The inverse of the same function turns a tap's yard cell into a square, so drawing and hit testing can't disagree. Four states, not two, because a bed with plantings turned the wrong way must be able to turn back.

**Rotate.** Clockwise 90° about the bed's center, then snapped: the new corner is `yardX + (width − height) / 2`, `yardY + (height − width) / 2` with Kotlin's truncating division. Truncation (not floor) makes two rotations of an odd-difference bed (say 3×6) land exactly where they started, so repeated rotating never drifts.

**Overlap.** Two footprints overlap when their open interiors intersect: `a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom`. Beds that share an edge touch but don't overlap, so beds can sit flush. Archived beds take no space.

**Free spot.** `findOpenPlacement(width, height, near, occupied)` searches rings of growing radius around a yard cell (the viewport center) and returns the first corner whose footprint, grown by a 1 ft gap on every side, overlaps nothing, so name tags don't collide; if no gapped spot exists it searches again allowing flush placement, scanning each ring in a fixed order so results are deterministic and testable. With at most 19 other 10×10 beds, it ends within a ring radius of about 50.

All of this lives in `data/YardGeometry.kt` as pure functions over a `BedPlacement(yardX, yardY, quarterTurns)` value and a `YardRect`, used by both the repository and the UI.

## Repository API

`GardenRepository` stays the UI's only entry point. Each write runs in one transaction that re-reads the active beds, so two quick edits can't both pass a check that only one should. `Bed` gains `placement: BedPlacement` and a computed `footprint`.

| Function | Does | Fails with |
| --- | --- | --- |
| `observeYard(): Flow<List<Bed>>` | Active beds, live | — |
| `observeYardPlantings(): Flow<List<Planting>>` | Active plantings in all active beds, in one query | — |
| `addBed(name, rowCount, columnCount, placement): Long` | Creates a bed | Size out of range → `IllegalArgumentException`; 20 active → `BedLimitException`; overlap → `BedOverlapException` |
| `placeBed(bedId, placement)` | Moves and/or rotates in one call | Overlap → `BedOverlapException`; archived bed → `IllegalStateException` |
| `renameBed(bedId, name)` | Trims, rejects blank | `IllegalArgumentException` |
| `removeBed(bedId, today): BedRemoval` | Deletes a bed with no planting rows, archives one with history; returns `Deleted` or `Archived` | Any active or planned planting → `BedNotEmptyException(squares)` |
| `nextDefaultBedName(): String` | "Bed N", with N the lowest number no active bed uses | — |
| `findOpenPlacement(rowCount, columnCount, near): BedPlacement` | Ring search from the geometry module over active beds | — |

Existing planting functions keep their signatures. `plant` also rejects an archived bed.

**Typed failures.** The three new exceptions sit next to `SquareOccupiedException` in `Models.kt`. View models map them to `@StringRes` messages, per our code style. `BedNotEmptyException` carries the occupied squares so the blocked-removal dialog can count them and "Show squares" can outline them.

**Default names.** Numbers aren't reserved, so a removed Bed 3 frees "Bed 3" for the next new bed. Archived beds keep their names, and history stays unambiguous because plantings reference bed ids, not names. Names don't have to be unique; the user can rename freely.

## UI architecture

The yard map is the only screen, so there's still no navigation library. A custom `Layout` places one composable per bed, each bed draws its squares on a `Canvas`, and one gesture handler on the map routes every touch. That keeps the map at about 20 nodes instead of up to 2,000, which is what makes pan and pinch smooth on a cheap phone.

**Packages.**

- `ui/yard/`: `YardRoute`, `YardScreen`, `YardViewModel`, `YardUiState`, plus `YardMap`, `YardBed`, `BedNameTag`, the add-bed sheet, the bed edit tray and the removal dialogs.
- `ui/planting/`: the v1 planting sheets, clear dialog and display helpers, moved from `ui/bed` and otherwise unchanged. `Square` gains `bedId`.
- `ui/bed/` `BedGrid`, `CropTile`, `BedRoute`, `BedScreen` and `BedViewModel` are deleted.

**Viewport.** A `YardViewport` state holder (like `LazyListState`) owns zoom, in pixels per foot, and pan offset, and survives rotation via `rememberSaveable`. It's view state, not app state, so it lives in the composition and is passed down, not in the view model. Zoom runs from "fit all beds plus a 1 ft margin" to 72dp per foot (the v1 square size). It also offers `animateToFit(rect)` for "Fit all", tap-to-zoom on a bed and "Show squares".

**Rendering.** Pan moves beds in the layout's placement step only, so dragging the map never recomposes or remeasures anything. Zoom remeasures the 20 beds and redraws. Each `YardBed` draws frame, soil, per-crop tint, dashed planned outlines and selection or invalid outlines, using the theme's `GardenColors`. Squares are drawn at their yard cells via the geometry module, so a rotated bed needs no canvas rotation and crop letters always stay upright. Letters draw with a cached `TextMeasurer` only when a square is at least 28dp, per the design. Beds fully off screen aren't placed. Name tags are separate `Text` composables above each footprint, so they stay crisp. They truncate with a literal "..." per the design; Compose's built-in ellipsis is the single … character, so `BedNameTag` fits the text itself with `TextMeasurer`.

**Gestures.** One `pointerInput` on the map, with one detector, so pan, pinch, tap, long-press and bed drag can't fight each other:

- Pinch zooms about the focal point in every mode.
- Garden mode: drag pans. A tap hit-tests screen → yard cell → bed → square and opens the square when squares are at least 28dp per foot; below that it animates fit-to-bed. A tap in a bed's name tag strip (20dp above the bed, at least 60dp wide so narrow beds stay tappable) opens that bed's edit tray. A 500ms press-and-hold on a bed opens the tray with that bed already dragging, so press-and-drag is one gesture.
- Editing a bed: a drag that starts inside the selected bed moves it; any other drag pans. A tap on another bed or its name tag switches the selection. A tap on empty map, or Done in the tray, returns to garden mode. Squares aren't tappable while editing.

During a bed drag the screen converts the finger to a snapped corner and calls `onBedDrag(bedId, placement)` only when the snapped cell changes, at most a few times per second. The view model checks overlap with the geometry module and exposes `BedDrag(bedId, placement, isValid)`, which drives the red outline. `onBedDrop` commits a valid spot through `placeBed` or clears the drag so the bed animates back.

**View model.** `YardViewModel` exposes one `StateFlow<YardUiState>`: active beds, active plantings grouped by bed, today, mode (`Garden`, `Editing(bedId, drag)` or `Highlight(bedId)`), and one `Overlay` sealed interface covering the v1 planting overlays plus the add-bed sheet, limit notice, removal confirm and removal blocked. One overlay value keeps sheets and selection from disagreeing, the rule we set in v1. The v1 form logic moves into a plain `PlantingEditor` class the view model delegates to, so neither file passes the 300-line limit.

**Show squares.** From the blocked-removal dialog, the view model enters a `Highlight(bedId)` mode: the bed's occupied squares get a highlight outline and a banner shows the live count, derived from the same plantings flow, so clearing a square updates it with no extra query. At zero the banner offers Remove, which calls `removeBed` as usual.

**Accessibility.** Each bed exposes a semantics node (name, size, crop count), so tests and TalkBack can find beds. Individual squares have no accessibility node in this release; square-level TalkBack is in the backlog.

## Testing

All tests run on the JVM with `testDebugUnitTest`, locally on the Lenovo and in CI, with no emulator.

| Layer | Kind | Covers |
| --- | --- | --- |
| `YardGeometry` | Plain JVM | Footprint for all four turns; square ↔ yard cell round-trips for every square of 1×1, 3×6, 4×8 and 10×10 beds in every turn; rotate twice returns home; edge-touching isn't overlap; ring search is deterministic and never overlaps |
| Migration 1 → 2 | Robolectric + `MigrationTestHelper` | A v1 database with a bed, crop and planting opens as an empty v2 yard and matches the v2 schema |
| `GardenRepository` | Robolectric, in-memory Room | Size limits; 21st active bed rejected, archived beds don't count; overlap rejected on add, move and rotate, archived beds ignored; planned planting blocks removal; delete vs archive; archived beds leave the yard flows and can't be planted |
| `YardViewModel` | Robolectric | Mode changes, drag validity, invalid drop reverts, typed failures become string ids, a new bed opens in the edit tray, tapping another bed switches the selection |
| `YardScreen` | Compose UI | Empty state, add a bed, tap a square opens the planting sheet, blocked removal shows its count |

Compose UI tests tap squares by position: a test helper converts (bed, row, column) to a screen offset through `YardGeometry`, so tests don't duplicate the math. Migration tests need `room-testing` and `app/schemas` added to the test assets.

## Build sequence

Four PRs, in order. Each leaves the app working end to end, runs as a build thread on the Lenovo, and passes the local check before pushing.

1. **Data layer v2.** Schema v2 and migration, `YardGeometry`, the new repository functions and exceptions, glossary entries (Yard, Footprint, Placement, Archived) and the decisions entry. The v1 screen keeps working because `getOrCreateDefaultBed` stays one more PR, now placing its bed at (0, 0).
2. **Yard map with planting.** `YardRoute` replaces `BedRoute`: viewport, bed rendering, garden-mode gestures, empty state, add-bed sheet with ring-search placement, and the planting sheets moved to `ui/planting`. Deletes `getOrCreateDefaultBed` and the v1 grid. After this PR the app is multi-bed, just without rearranging.
3. **Edit beds.** The bed edit tray (press-and-hold or name tag), bed drag with live overlap outline, rotate, rename, "Fit all", and a new bed opening in the tray.
4. **Remove and limits.** Blocked-removal dialog with "Show squares", confirm dialogs for delete and archive, and the 20-bed notice.

PRs 3 and 4 are independent in behavior but both edit `YardViewModel` and `YardUiState`, so they run one after the other to avoid merge churn. PR 2 is the largest; if review finds it past about 1,500 changed lines, the add-bed sheet splits into its own PR.

## Product decisions

Justin decided these on 2026-12-05.

- **Flush beds are allowed.** Beds may share an edge with no gap; only interiors can't overlap.
- **Bed numbers aren't reserved.** A new bed takes the lowest "Bed N" no active bed uses.
- **Square-level TalkBack is in the backlog.** Beds are TalkBack-readable in this release; individual squares aren't.
