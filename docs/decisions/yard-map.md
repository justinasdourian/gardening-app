# Yard map decisions

Yard map rendering, gestures, geometry, and editing or removing beds. Newest first. Each entry records what we decided and why, so we don't relitigate it. Other areas: [decisions index](README.md).

## 2026-12-28: The map re-fits only a view nothing has moved since Fit all

`YardViewport.isFramingAll` is set by Fit all and cleared by any pan, pinch or move of the map's own. Only then does a change of size (turning the phone, a new text size, the reminder bar growing) frame every bed again. Alternative: judge it by the zoom matching fit all, as before; rejected because a view she had only panned jumped back when the map changed size.

## 2026-12-28: Cards over the map move the map, not the card

The add-a-bed card is at most two thirds of the map, with its fields scrolling and its button pinned, and the map zooms out past its usual limits if the outline needs it to stay in view. The selected planting's card keeps its buttons pinned and scrolls its facts. After a new planting is saved or a plan canceled, the planting moves to the middle of the open map at the same zoom. On a screen under 480 dp tall the map drops the reminder bar and puts the header on one line. Alternative: a full-screen sheet for adding a bed at large text; rejected because she places the outline by seeing it.

## 2026-12-11: Zoom out limit is separate from fit all

`YardViewport` keeps two zooms: fit all (every bed plus 1 ft, capped at the maximum) and the lower limit, `min(fit all, room's narrower side / MIN_VISIBLE_YARD_FEET)` with `MIN_VISIBLE_YARD_FEET = 40`. Showing all, which re-frames on rotation, is judged against fit all, not the limit, so a view zoomed out to the limit keeps its center when the phone turns. The limit uses the room left by the controls' insets, as fitting does. Alternative: lower the single limit and let "showing all" follow it; rejected because rotating a fully zoomed out lone bed would then re-frame it instead of keeping its place. Supersedes "Zoom limits" in the 2026-12-05 entry. Auto-panning when a drag nears the screen edge is out of scope.

## 2026-12-07: A bed's frame sits outside its footprint

- **Every square is one full foot on screen**, and the wood frame is drawn around the footprint. With the frame inside, each bed squeezed its squares by a different amount per axis, so a 2 × 8 bed's squares were taller than wide. Squeezing both axes equally was rejected: squares would differ between beds and long beds would stop short of their footprint.
- **All frames are drawn under all squares**, so beds that touch don't cover each other. The bed being edited is lifted above its neighbors with its own frame. A thin seam of yard marks where two beds touch, or they read as one.

## 2026-12-06: Rotating the yard map

The map's view (zoom and offset) survives rotation, but the offset is measured from the map's top-left corner, so a rotation left the beds cut off or off-center until the user tapped Fit.

**Decision.** `YardViewport.resizeTo` handles a new map size. A view that showed every bed fits them all again. Any other view keeps the same yard point at the middle of the map. The saver stores the old size and whether every bed was showing, because a restored viewport has no zoom limits until the beds are measured. Alternatives: always re-fit on rotation, rejected because it throws away a zoomed-in view; always keep the center, rejected because a fitted yard then stays cut off in the new shape.

## 2026-12-06: Empty-yard map starts at a real zoom

On a phone the app hit an ANR and "Couldn't add the bed" on an empty yard. The viewport is only configured when beds exist, so an empty yard stayed at its initial 1 px per foot. That made the map's center cell about (540, 1100) ft, past the 1000 ft limit that `BedEntity` enforces (the add failed as `IllegalArgumentException`), and the dot grid drew tens of thousands of circles per frame.

**Decision.** `YardViewport.showEmptyYard` sets a fixed 36dp per foot with the origin at the map's center, so the first bed lands near (0, 0). `centerCell` is also clamped to half the yard limit, because panning is unbounded, and `drawDotGrid` skips dots closer than 6dp. Alternative: zoom the empty yard to fit a default bed; rejected as more code for the same result.

## 2026-12-06: Removing beds and the full-yard notice

Implements PR 4 of the [multi-bed tech spec](../shipped/multi-bed/tech-spec.md).

**Asking decides on the live crop count.** Remove in the tray (or on the banner) counts squares with a crop from the yard state the screen already shows, planned ones included. Any crop opens the blocked dialog; none opens the confirm. The repository still refuses a bed with crops (`BedNotEmptyException`), so if a crop lands between asking and confirming, the confirm turns into the blocked dialog instead of failing. Alternative: always call `removeBed` and read the exception; rejected because the confirm has to be shown before anything changes.

**History wording comes from a query.** The confirm says "deleted" or "history is kept" before the user commits, so `hasPlantingHistory` asks the database whether any planting row, cleared or not, exists. It is the same test `removeBed` uses to choose delete or archive, so the words always match what happens.

**Show squares is a mode, not a dialog state.** `YardMode.Highlight(bedId)` outlines the bed's squares with a crop in the error color and frames the bed. Squares stay tappable there, so the user clears them one by one with the usual sheets. The banner count reads the same plantings flow, so it needs no extra query, and at zero it offers Remove. Tapping a bed's name tag or holding it leaves the mode and opens the edit tray, as in the design.

**Removal ends in Garden mode with a note.** Whether the bed was deleted or archived, the map returns to Garden and a snackbar says "removed", with "Its planting history is kept" for an archived bed.

**The full-yard notice replaces the inline error.** Tapping Add bed with 20 active beds opens a notice dialog instead of a form that would fail. The limit error in the add sheet is gone; if another change fills the yard while the sheet is open, the sheet is replaced by the same notice. The repository's `BedLimitException` is still the real guard.

## 2026-12-06: Editing beds on the map

Implements PR 3 of the [multi-bed tech spec](../shipped/multi-bed/tech-spec.md).

**One detector, now with press-and-hold and bed drag.** A touch inside touch slop is a tap, or a press-and-hold after 500ms (the system long-press timeout). Past slop it drags the selected bed if it started inside that bed, otherwise pans. Press-and-hold on a bed selects it and keeps following the finger, so press-and-drag is one gesture. Holding on empty yard picks nothing up and the touch carries on as a pan, so a slow start never makes the map ignore a drag.

**The view model decides, the map snaps.** The map turns the finger into a snapped corner and reports it only when the cell changes. `BedEditor` checks overlap with the geometry module and keeps `BedDrag(placement, isValid)` in the mode, which colors the outline. The drag is cleared only after the save finishes, so the bed doesn't flick back to its old spot before the database catches up.

**Slide back.** A bed let go over another eases from where it was dropped to its old spot over 280ms, with a note. Nothing is saved, so the animation is pure view state in the map.

**Rotating checks first.** `rotate` tests the turned footprint against the other beds and says so if there's no room, rather than relying on the repository's exception. The repository still enforces it.

**View model split again.** Bed editing lives in `BedEditor`, next to `PlantingEditor`, and the view model only delegates. Both move the same `overlay` flow, so a sheet and an edit tray can't disagree.

## 2026-12-06: Yard map rendering and gestures

Implements PR 2 of the [multi-bed tech spec](../shipped/multi-bed/tech-spec.md).

**One canvas per bed.** Each `YardBed` is one composable that draws its frame, squares, crop letters and name tag itself. A custom `Layout` sizes each one to its footprint at the current zoom and places it from the viewport, reading zoom in measure and pan only in placement, so a pan never remeasures. Alternative: a composable per square (up to 2,000 nodes); rejected for pan and pinch smoothness.

**Name tags are drawn, not composables.** The spec made them `Text` composables fitted with `TextMeasurer`. They are drawn by the bed's own canvas with the same fitting (`fitName`, a binary search over prefixes ending in a literal "..."). That keeps one node per bed and still crisp text. The tag strip sits above the bed's bounds, which draw outside their node unclipped.

**One gesture detector.** `detectYardGestures` handles tap, pan and pinch in a single `awaitEachGesture`, so they can't fight. A touch inside touch slop is a tap at its start. Long press and bed drag join it in the edit PR.

**Zoom limits.** The smallest zoom is the one that shows all beds plus 1 ft, so the user can't lose the yard; the largest is 72dp per foot (the v1 square size). `YardViewport.configure` takes the beds' bounds and the room the controls need, and computes both ends together so the insets used for the minimum and for fitting can't disagree.

**First fit.** The map frames the beds once, without animation, the first time it has a size and beds. An empty yard resets that, so the first bed added is framed.

**Add bed.** New beds go to the free spot nearest the middle of the map (`findOpenPlacement`), and the form is part of the single `Overlay`. Width counts columns and length counts rows, so a 4 × 8 bed is the v1 8-row, 4-column bed. If the repository refuses (20 beds), the sheet shows the message; the dedicated limit notice arrives in PR 4.

**View model split.** The v1 planting form logic moved unchanged into `PlantingEditor`, which the view model delegates to, so neither file nears the 300-line limit.
