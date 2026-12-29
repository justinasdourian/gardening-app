# Screen and form decisions

App shell, tabs, bed grid, planting forms, notes, clear and cancel flows, History. Newest first. Each entry records what we decided and why, so we don't relitigate it. Other areas: [decisions index](README.md).

## 2026-12-22: The shell asks a screen whether to hide the tab bar

The Garden and Seeds tabs hand `GardenApp` a function that reads their state (`HideTabBarWhile`), and the shell calls it while it lays out the bar. So the bar comes and goes in the same frame as the tray or form. Before, each screen reported from a `LaunchedEffect`, which left a frame or two with neither the tray nor the bar, and the map jumped. Hoisting the tray and form state into the shell was rejected: it moves each tab's view model and saved state out of its route. Drawing the bar inside each route was rejected: switching tabs would build a new bar each time.

## 2026-12-21: One zoomable map; the close-up is gone

The garden map does everything the close-up did (see [planting-areas.md](planting-areas.md)). This replaces the 2026-12-19 entry below. `ui/bed/` is removed, what it held for plantings lives in `ui/yard/`, and `YardViewModel` owns the selection, the new planting and the planting sheets. `YardMode` carries the selection, so only one of a bed edit, a new bed, a selected planting or a new planting can be open. The tab bar hides while any tray is open.

**The view model is split by job.** `PlantingSelection` (taps and trays), `PlantingMover` (saving a size) and `PlantingEditor` (the sheets) hang off `YardViewModel`, like `BedEditor` and `BedRemover`. Rejected: a second view model for plantings, which would need the two to agree on what is selected and what the map shows.

## 2026-12-19: Tapping a bed opens its close-up; the map no longer plants

Planting moved off the map into a full-screen bed close-up (see [planting-areas.md](planting-areas.md)). A tap on a bed opens it, press and hold still moves it, and the old `Square` tap target is gone. The Garden tab shows the map or the close-up from a saveable open-bed id, so going back returns to the map at its zoom, and the tab bar hides while a close-up is open. Rejected: Navigation Compose, for one extra screen in a tab.

## 2026-12-06: Notes autosave

Notes are written when they are left, not on each keystroke: the editor on close and when the app or screen stops, the clear sheet when its field loses focus, the sheet is dismissed or the app stops. Writing per keystroke was rejected as many writes for no gain. After a failed save the editor stays open, and closing it again leaves without saving.

## 2026-12-06: History details

- **The History tab keeps its own two-step stack**, a saved planting id plus a saved "editing notes" flag, with a `BackHandler`. No navigation library, per the app shell entry below.
- **Any press of the History tab shows the list**, as the approved prototype does. Open details survive rotation and process death. `GardenApp` passes History a press count, and details show only while it matches the count they were opened at.
- **Details have their own view model** following one planting, so saved notes show at once.

## 2026-12-06: App shell and tabs

`GardenApp` is a `Scaffold` with a Material 3 `NavigationBar` and a `SaveableStateHolder` keyed by tab, so the map keeps its zoom and position across switches. System back on History returns to Garden. The bar hides while a bed's edit tray is open; the Garden tab reports that up.

- **No navigation library yet.** Navigation 3 is the likely choice once there are deeper screens, but keeping a hidden tab's state there is a recipe we would have to verify. Navigation Compose 2.x was rejected because new work should start on 3.
- **History searches in memory**, with `CropNames.key`, not SQL `LIKE`: one gardener has at most a few thousand rows, and it avoids a second query with wildcard escaping.
- **A row with no notes says "No notes yet"**, as the approved design shows. The tech spec's test list said such a row has no notes line; the design wins.
- **Tests reset Main in a rule** (`MainDispatcherRule`), after view models are cleared and the database is closed. Resetting it earlier failed `YardViewModelTest` at random.

## 2026-12-06: Notes editor and the clear sheet

Implements PR 2 of the [planting history tech spec](../shipped/history/tech-spec.md).

**One editor, shown as a full-screen dialog.** `NotesEditorRoute` owns its own `NotesEditorViewModel` (load by planting id, edit, explicit Save, discard check), so the map and, later, History details share the limit and discard rules. It is a full-screen `Dialog`, not a composable inside a tab shell, so the map can open it today and PR 3's History can open it the same way without the shell knowing about it. Back and the close button ask "Discard your changes?" only when the text changed. Alternative: a composable hosted by the tab shell, rejected because it needs the shell (PR 3) to exist first and forces every opener to route through it.

**A view model per opening.** The activity keeps view models by key, so a fixed key would give a reopened editor the previous draft. Each opening saves a random key, which survives rotation and is new next time. Cost: a closed editor's small view model stays until the activity ends.

**Clear is a bottom sheet with notes, prefilled.** `Overlay.Clear` carries the notes text, starting as the planting's notes, and `clearSquare` saves it with the date in one call. The sheet decides cancel versus clear from `Overlay.Clear.isCancelingPlan`, fixed when the dialog opens (see the data layer entry). Notes stop at 5,000 characters as typed, in both the sheet and the editor. Saving, closing or discarding the editor returns to the bare map, not the square sheet, as in the approved prototype. The toast "cleared, find it in History" waits for PR 3, when the History tab exists.

## 2026-12-06: Field labels, date hints and canceling a plan

Justin's phone review found three kinds of field label (above the box, in its border, or inside it until focused) and a Plants stepper that sat lower than the Planting date beside it. Approved design: [copy and form polish](https://claude.ai/artifact/AqoURtMqdZkeYzMbYsaHa6) (repo source: [docs/shipped/copy-form-polish/design](../shipped/copy-form-polish/design/Main.dc.html)).

**Field labels.** Every text, date and number field is a `LabeledTextField`: an outlined field whose label always sits in its top border (`TextFieldLabelPosition.Cutout(isAlwaysMinimized = true)`), with a grey example inside while empty. Steppers (`StepperField`) are the same field with − and + as its icons, so a stepper and a date field side by side line up. Hints go in the field's supporting text, under the box, and rows of fields are top-aligned. Only Material's state-based `OutlinedTextField` takes a label position, so `LabeledTextField` mirrors the hoisted `String` into a `TextFieldState`. It only copies a new value in when the value didn't come from its own typing, so a slow round trip through the view model can't drop a keystroke. Alternatives: labels above every box, rejected because it adds a line per field to sheets that already fill the screen; the default floating label, rejected because it is the inconsistency Justin reported. *Changed on 2026-12-07 by the Garden Patch restyle: the label now sits above a filled field (`TextFieldLabelPosition.Above`), in every field alike.*

**Date hints.** Every date field says how far the date is from today, in both directions: "4 days ago", "Yesterday", "Today", "Planned · tomorrow", "Planned · in 21 days". Always in days, never weeks or months, because seed packets and harvest times count days.

**Canceling a plan.** A planned planting never went in, so asking when it "came out" made no sense. Its details sheet offers Cancel plan, and the dialog asks no date. It still clears the planting the same way (its removal date is its planned date, as `defaultRemovalDate` already chose), so no data changes. Alternative: delete the planned row, rejected because rows are never deleted.

## 2026-12-05: Bed grid screen (v1)

The approved [mockup](https://claude.ai/artifact/4NLRTsJ5EweDXj412C7iDM) is the spec. Its Tweaks panel was for review only, so per-crop color is always on.

**Screen state.** `BedViewModel` owns everything on screen, including which sheet or dialog is open (`Overlay`). One state object means the grid's selected outline, the sheet and the form can't disagree. The sheets' dozen callbacks are grouped in `BedOverlayCallbacks` so `BedScreen` stays readable.

**Crop colors.** A crop's tint is picked by its id from an 8-color palette (`GardenColors.cropTint`). Ids never change, so a crop keeps its color for life, and the first eight crops all differ. Hashing the name was the alternative, but it can give two crops in the same bed one color. `Planting` carries `cropId` for this. *Replaced on 2026-12-07 by the Garden Patch restyle: a crop's color is now the wash of its drawing, picked by name.*

**Today.** Read from an injected `Clock` and re-read when the screen resumes, so day counts and planned squares are right past midnight.

**Theme.** A fixed light palette from the mockup, with no dynamic color or dark mode in v1. The wood, soil and crop tints are designed against that background.

**Grid size.** Squares are up to 72dp and shrink so the whole 8x4 bed fits without scrolling.

**Clearing a planned planting.** The data layer rejects a removal date before the planting date, so the clear dialog starts at the later of today and the planting date, and its date picker blocks earlier dates.
