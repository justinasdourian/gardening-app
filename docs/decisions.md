# Decisions log

Newest first. Each entry records what we decided and why, so we don't relitigate it later.

## 2026-12-11: Heirloom rebrand

From the [Heirloom tech spec](tech-spec-heirloom.md). The rebrand changes no data.

- **The package id `com.gardeningapp` stays.** Changing it makes Heirloom a different app to Android, so 1.0.0 couldn't upgrade to it.
- **The release key alias `garden-patch`, its keystore and its secrets stay.** The alias is internal. Renaming it means re-exporting the key into Actions secrets for no user benefit.
- **Classes named for the garden keep their names** (`GardenApplication`, `GardenTheme`, `GardenApp`, `GardenRepository`): they name the subject, which hasn't changed. The theme style `Theme.GardenPatch` was the old brand name, so it is now `Theme.Heirloom`.
- **The launcher icon's calyx has its 0.62 squash baked into its points,** and the monochrome layer is one path with the calyx notched out of the outline, because VectorDrawable has no scale-on-a-path or masks. The brand SVGs stay the masters in `docs/brand/heirloom/`.
- **The splash uses `core-splashscreen`, held to 700 ms.** One theme (`Theme.Heirloom.Starting`) covers Android 8 to 16; platform attributes in `values-v31` alone would leave 8 to 11 on a blank white window and need two code paths. The system drops the splash at the first frame, which would cut off the icon's pop, so `MainActivity` holds it until the yard has loaded and 700 ms have passed (the floor is skipped when animations are off). It waits only on a cold launch: a recreated activity (rotation, dark mode, process death) is released at once, since the restored tab may never load the yard. Android 8 to 11 show the still launcher foreground, because the compat library shows an animated icon's first frame, a tomato with no calyx. The splash fades out over 300 ms on every launch: one path is simpler than fading only before the welcome, and a cut looks abrupt either way.
- **The welcome flag lives in Preferences DataStore, behind `GardenRepository`, and is set on the yard's first load.** A Room table would be schema v4 and a migration for one boolean; SharedPreferences reads from disk synchronously; "welcome while no bed has ever existed" would replay on every launch until a bed is added. The view model decides once, on first load: welcome if the flag is unset and there are no beds, and the flag is set either way, so an upgrader never sees it, even after removing every bed. The welcome lasts until the first bed exists. The yard reports as loaded only once this is decided, so the splash never lifts onto a header that then disappears.
- **The wordmark writes on as a clip reveal from the left, over the wordmark VectorDrawable.** A true pen-stroke version can replace it later without changing anything else. The mark reuses the existing `HeirloomMark` composable at 120 x 110 dp, not a second VectorDrawable. A recreated activity shows the welcome's end state instead of replaying it.

## 2026-12-07: APK releases on request

Justin wants a downloadable APK on GitHub, published when he says so.

- **A manual workflow (`release.yml`), not a build per merge.** Per-merge releases would pile up near-identical APKs that nobody can tell apart. A tag-push trigger was left out: one way to release is enough, and the workflow creates the tag.
- **The version is typed at release time** and passed as `-PappVersion`. `versionCode` is computed from it, so no version-bump PR is needed and codes only go up. Local and CI debug builds stay at 0.1.0.
- **A permanent release key, held outside the repo** and in two Actions secrets. Justin creates it with `scripts/create-release-key.ps1` and keeps the backup. Android won't update an app signed with a different key, so losing it forces every user to uninstall and lose their garden. The public debug key never signs a release. A protected GitHub environment for the secrets was skipped: only the owner can push to this repo, and fork pull requests don't get secrets.
- **R8 stays off.** A smaller APK isn't worth debugging shrinker problems yet.
- **The app has now shipped** once the first release is out: every schema change needs a migration.

## 2026-12-07: License for the public repo

Justin chose the **PolyForm Noncommercial License 1.0.0** so the repo can be public as a portfolio piece that people can download and use, while commercial use stays his. Alternatives: no license (all rights reserved; people couldn't legally build or install it), GPL-3.0 (open source, but allows commercial use and resale) and Apache-2.0 (allows closed commercial clones).

- **The notice lives in `LICENSE.md`, `NOTICE` and the README, not in file headers.** Headers on every file add noise and need a CI check to stay complete. One license for the whole repo makes them unnecessary.
- **Gabarito stays under the OFL**, listed in `NOTICE`. Its license text already ships in the APK under `assets/licenses`.
- **The name and icon are excluded** from the license in `NOTICE`. Copyright licenses don't grant trademark rights, so this just says so plainly.

## 2026-12-07: A bed's frame sits outside its footprint

- **Every square is one full foot on screen**, and the wood frame is drawn around the footprint. With the frame inside, each bed squeezed its squares by a different amount per axis, so a 2 × 8 bed's squares were taller than wide. Squeezing both axes equally was rejected: squares would differ between beds and long beds would stop short of their footprint.
- **All frames are drawn under all squares**, so beds that touch don't cover each other. The bed being edited is lifted above its neighbors with its own frame. A thin seam of yard marks where two beds touch, or they read as one.

## 2026-12-06: Garden Patch restyle

From the [restyle tech spec](tech-spec-restyle.md). The restyle changes no data.

- **Gabarito ships as five static TTFs** in `res/font`. Downloadable Google Fonts were rejected because they need Play services, load late and break previews. One variable font would be smaller, but weight handling is less predictable in previews and Robolectric.
- **Crop icons are path layers drawn by our own `drawCrop`.** Vector drawables can't dash a stroke for planned crops, can't drop detail layers at small sizes and don't draw on the yard canvas.
- **A crop finds its drawing by exact name, plural, last word, then a short alias list.** Exact match only would give "Cherry tomato" and "Peas" letter seals.
- **The app keeps `com.gardeningapp`** under the new name. A new `applicationId` installs as a second app and leaves the garden behind.
- **`surfaceContainerLow` is Paper, the other containers are Husk.** It is Material's role for sheets, which the design keeps white. Husk everywhere would need a color override on every sheet.
- **Light status-bar icons arrive with the Roma header** (build PR 4), not with the theme: before the header is red, white icons would vanish on the white page.
- **Off-screen beds are measured but not placed**, so they aren't drawn. With 20 full beds on the Pixel 9 Pro XL, panning and button zoom stayed smooth, so the planned fallback, an `ImageBitmap` cache per crop, wasn't needed. A bed left unplaced also leaves the semantics tree, so tests can't find an off-screen bed by its description; taps are unaffected.
- **`CropIcon`'s size is the drawing's side**, with a wash tile 1.25 times larger around it, matching the canvas's tile-to-icon proportions.
- **A planned crop has no color at all**: every line is dashed Ink and highlights are left out. The icon canvas only hid the fills; the written rule wins.
- **The header sets the status bar's icons itself**, white while it is red and dark again when it leaves the screen. Setting them from the app shell would need the shell to know about edit mode.
- **A bed's name tag is one line of the name's style tall**, so it and its touch area grow with the phone's font size. A fixed 18 dp tag let large text hang out of it.
- **The header keeps the full summary**, including the bed count the canvas leaves out. It sits beside the title when both fit and drops below when they don't.
- **The map works out what was planted or cleared by comparing what it shows** before and after, rather than the view model sending events. It needs no new state, and the first load, a removed bed and a planned crop animate nothing.
- **Sheets keep Material's own slide.** Setting their timing means replacing the theme's experimental motion scheme, which also changes every other component.
- **With animations turned off, plant and clear still fade for 150 ms**, as the design asks. Everything else follows the system and doesn't animate.
- **The planting details sheet opens fully**, like the other sheets. Half open, it could hide Clear and Edit.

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

Implements PR 2 of the [planting history tech spec](tech-spec-history.md).

**One editor, shown as a full-screen dialog.** `NotesEditorRoute` owns its own `NotesEditorViewModel` (load by planting id, edit, explicit Save, discard check), so the map and, later, History details share the limit and discard rules. It is a full-screen `Dialog`, not a composable inside a tab shell, so the map can open it today and PR 3's History can open it the same way without the shell knowing about it. Back and the close button ask "Discard your changes?" only when the text changed. Alternative: a composable hosted by the tab shell, rejected because it needs the shell (PR 3) to exist first and forces every opener to route through it.

**A view model per opening.** The activity keeps view models by key, so a fixed key would give a reopened editor the previous draft. Each opening saves a random key, which survives rotation and is new next time. Cost: a closed editor's small view model stays until the activity ends.

**Clear is a bottom sheet with notes, prefilled.** `Overlay.Clear` carries the notes text, starting as the planting's notes, and `clearSquare` saves it with the date in one call. The sheet decides cancel versus clear from `Overlay.Clear.isCancelingPlan`, fixed when the dialog opens (see the data layer entry). Notes stop at 5,000 characters as typed, in both the sheet and the editor. Saving, closing or discarding the editor returns to the bare map, not the square sheet, as in the approved prototype. The toast "cleared, find it in History" waits for PR 3, when the History tab exists.

## 2026-12-06: Planting history data layer (schema v3)

Implements PR 1 of the [planting history tech spec](tech-spec-history.md).

**Canceled is a flag.** `plantings.isCanceled` marks a plan canceled before it went in; its removal date stays its planned date. Today a canceled plan looks the same as a crop pulled the day it went in, and History must hide one and show the other. Alternatives: a status enum (active, cleared, canceled), rejected because active and cleared already derive from `removedDate` and two sources would drift; deleting canceled rows, rejected because rows are never deleted and the PRD keeps their notes.

**Bed name is copied at clearing.** `clearedBedName` is set when a planting is cleared (or canceled), so renaming a bed later doesn't rewrite its history. While growing, History shows the bed's current name: the query returns `COALESCE(clearedBedName, beds.name)`, so the rule lives in one place. Alternative: a bed-name history table with date ranges, rejected as more code for a question only History asks.

**Migration 2 to 3 hides same-day pulls.** It backfills `clearedBedName` with each bed's current name and sets `isCanceled` where `removedDate = plantedDate`. This also hides a crop that was really pulled the day it went in, which is almost always a correction; the rows stay. The alternative, marking none, would list every canceled plan in History as a zero-day planting. `fallbackToDestructiveMigration` stays banned.

**Notes limit counts code points.** 5,000 Unicode code points, so an emoji counts as one, matching a counter the user sees. Notes are cleaned in the repository: trailing whitespace trimmed, blank becomes null, line breaks kept. Alternative: count UTF-16 chars, rejected because an emoji would count twice.

**Notes are required on `clearSquare` and `updatePlanting`.** A caller can't wipe notes by leaving the argument out; the map passes the planting's existing notes until PR 2 adds the editor. Alternative: default to null, rejected because it silently erases notes.

**The clear dialog remembers whether it cancels a plan.** `Overlay.Clear.isCancelingPlan` is fixed when the dialog opens, so a confirmation after midnight can't turn a cancel into a clear. `cancelPlan` then fails and the dialog shows its error.

## 2026-12-06: Rotating the yard map

The map's view (zoom and offset) survives rotation, but the offset is measured from the map's top-left corner, so a rotation left the beds cut off or off-center until the user tapped Fit.

**Decision.** `YardViewport.resizeTo` handles a new map size. A view that showed every bed fits them all again. Any other view keeps the same yard point at the middle of the map. The saver stores the old size and whether every bed was showing, because a restored viewport has no zoom limits until the beds are measured. Alternatives: always re-fit on rotation, rejected because it throws away a zoomed-in view; always keep the center, rejected because a fitted yard then stays cut off in the new shape.

## 2026-12-06: Field labels, date hints and canceling a plan

Justin's phone review found three kinds of field label (above the box, in its border, or inside it until focused) and a Plants stepper that sat lower than the Planting date beside it. Approved design: [copy and form polish](https://claude.ai/artifact/AqoURtMqdZkeYzMbYsaHa6) (repo source: [docs/design/copy-form-polish](design/copy-form-polish/Main.dc.html)).

**Field labels.** Every text, date and number field is a `LabeledTextField`: an outlined field whose label always sits in its top border (`TextFieldLabelPosition.Cutout(isAlwaysMinimized = true)`), with a grey example inside while empty. Steppers (`StepperField`) are the same field with − and + as its icons, so a stepper and a date field side by side line up. Hints go in the field's supporting text, under the box, and rows of fields are top-aligned. Only Material's state-based `OutlinedTextField` takes a label position, so `LabeledTextField` mirrors the hoisted `String` into a `TextFieldState`. It only copies a new value in when the value didn't come from its own typing, so a slow round trip through the view model can't drop a keystroke. Alternatives: labels above every box, rejected because it adds a line per field to sheets that already fill the screen; the default floating label, rejected because it is the inconsistency Justin reported. *Changed on 2026-12-07 by the Garden Patch restyle: the label now sits above a filled field (`TextFieldLabelPosition.Above`), in every field alike.*

**Date hints.** Every date field says how far the date is from today, in both directions: "4 days ago", "Yesterday", "Today", "Planned · tomorrow", "Planned · in 21 days". Always in days, never weeks or months, because seed packets and harvest times count days.

**Canceling a plan.** A planned planting never went in, so asking when it "came out" made no sense. Its details sheet offers Cancel plan, and the dialog asks no date. It still clears the planting the same way (its removal date is its planned date, as `defaultRemovalDate` already chose), so no data changes. Alternative: delete the planned row, rejected because rows are never deleted.

## 2026-12-06: Active beds can't share a name

The add and rename dialogs accepted a name another bed already had, so the map could show two "Bed A" tags.

**Decision.** `GardenRepository.addBed` and `renameBed` throw `BedNameTakenException` when another active bed has the same name, compared with `CropNames.key` (trimmed, whitespace-collapsed, case-insensitive). Archived beds don't count, so a name frees up once its bed is archived. The dialogs show an inline error and stay open. Alternatives: auto-suffix the name ("Herbs 2"), rejected because the user didn't choose that name; a database unique index, rejected because it can't ignore archived beds without a partial index and a migration.

## 2026-12-06: Standing designer, architect and builder roles

Fresh threads kept relearning the same setup: the local check, merge rules, adb on the phone and the copy tone. Each role is now an agent file in `.claude/agents/`, its repeatable jobs are skills in `.claude/skills/`, and design calls get their own log in `docs/design-decisions.md`.

**Shared logs, not per-agent memory.** Claude Code can give each agent a private memory folder. Rejected: it hides one role's decisions from the others and from review. Every role reads both logs, and changes show up in PRs.

**Roles are started by name.** Project threads and Remote Control sessions don't load an agent file on their own, so each role thread is told to read and follow its file. The files' `model` and `skills` fields apply when a session hands work to a role as a subagent.

**Sign-offs.** The designer signs off only on PRs that change UI, functionality or behavior, from the builder's phone screenshots, because the designer runs in the cloud and can't reach the phone. The architect reviews PRs that implement a spec or touch the data layer. Every merge to `main` needs Justin's OK or an explicit waiver.

## 2026-12-06: Empty-yard map starts at a real zoom

On a phone the app hit an ANR and "Couldn't add the bed" on an empty yard. The viewport is only configured when beds exist, so an empty yard stayed at its initial 1 px per foot. That made the map's center cell about (540, 1100) ft, past the 1000 ft limit that `BedEntity` enforces (the add failed as `IllegalArgumentException`), and the dot grid drew tens of thousands of circles per frame.

**Decision.** `YardViewport.showEmptyYard` sets a fixed 36dp per foot with the origin at the map's center, so the first bed lands near (0, 0). `centerCell` is also clamped to half the yard limit, because panning is unbounded, and `drawDotGrid` skips dots closer than 6dp. Alternative: zoom the empty yard to fit a default bed; rejected as more code for the same result.

## 2026-12-06: One committed debug keystore

Debug APKs were signed with whichever debug key the machine had: Android Studio uses `~/.android/debug.keystore`, and each CI runner generates a new one. Android won't update an app over one signed with a different key, so the CI `app-debug.apk` wouldn't install over an Android Studio build, or the reverse.

**Decision.** `app/debug.keystore` is committed, and `signingConfigs.debug` points at it with the standard `android` passwords. Local and CI debug builds now share one signature. It is public on purpose: it only signs debug builds. Alternatives: a CI secret (keeps CI and local different, defeats the purpose); asking the developer to copy their own key into CI (fragile). Release signing is separate and not set up yet, so this key must never sign a release.

**Cost.** An install signed with any other key must be uninstalled once, which clears its data.

## 2026-12-06: Removing beds and the full-yard notice

Implements PR 4 of the [multi-bed tech spec](tech-spec-multi-bed.md).

**Asking decides on the live crop count.** Remove in the tray (or on the banner) counts squares with a crop from the yard state the screen already shows, planned ones included. Any crop opens the blocked dialog; none opens the confirm. The repository still refuses a bed with crops (`BedNotEmptyException`), so if a crop lands between asking and confirming, the confirm turns into the blocked dialog instead of failing. Alternative: always call `removeBed` and read the exception; rejected because the confirm has to be shown before anything changes.

**History wording comes from a query.** The confirm says "deleted" or "history is kept" before the user commits, so `hasPlantingHistory` asks the database whether any planting row, cleared or not, exists. It is the same test `removeBed` uses to choose delete or archive, so the words always match what happens.

**Show squares is a mode, not a dialog state.** `YardMode.Highlight(bedId)` outlines the bed's squares with a crop in the error color and frames the bed. Squares stay tappable there, so the user clears them one by one with the usual sheets. The banner count reads the same plantings flow, so it needs no extra query, and at zero it offers Remove. Tapping a bed's name tag or holding it leaves the mode and opens the edit tray, as in the design.

**Removal ends in Garden mode with a note.** Whether the bed was deleted or archived, the map returns to Garden and a snackbar says "removed", with "Its planting history is kept" for an archived bed.

**The full-yard notice replaces the inline error.** Tapping Add bed with 20 active beds opens a notice dialog instead of a form that would fail. The limit error in the add sheet is gone; if another change fills the yard while the sheet is open, the sheet is replaced by the same notice. The repository's `BedLimitException` is still the real guard.

## 2026-12-06: Editing beds on the map

Implements PR 3 of the [multi-bed tech spec](tech-spec-multi-bed.md).

**One detector, now with press-and-hold and bed drag.** A touch inside touch slop is a tap, or a press-and-hold after 500ms (the system long-press timeout). Past slop it drags the selected bed if it started inside that bed, otherwise pans. Press-and-hold on a bed selects it and keeps following the finger, so press-and-drag is one gesture. Holding on empty yard picks nothing up and the touch carries on as a pan, so a slow start never makes the map ignore a drag.

**The view model decides, the map snaps.** The map turns the finger into a snapped corner and reports it only when the cell changes. `BedEditor` checks overlap with the geometry module and keeps `BedDrag(placement, isValid)` in the mode, which colors the outline. The drag is cleared only after the save finishes, so the bed doesn't flick back to its old spot before the database catches up.

**Slide back.** A bed let go over another eases from where it was dropped to its old spot over 280ms, with a note. Nothing is saved, so the animation is pure view state in the map.

**Rotating checks first.** `rotate` tests the turned footprint against the other beds and says so if there's no room, rather than relying on the repository's exception. The repository still enforces it.

**View model split again.** Bed editing lives in `BedEditor`, next to `PlantingEditor`, and the view model only delegates. Both move the same `overlay` flow, so a sheet and an edit tray can't disagree.

## 2026-12-06: Yard map rendering and gestures

Implements PR 2 of the [multi-bed tech spec](tech-spec-multi-bed.md).

**One canvas per bed.** Each `YardBed` is one composable that draws its frame, squares, crop letters and name tag itself. A custom `Layout` sizes each one to its footprint at the current zoom and places it from the viewport, reading zoom in measure and pan only in placement, so a pan never remeasures. Alternative: a composable per square (up to 2,000 nodes); rejected for pan and pinch smoothness.

**Name tags are drawn, not composables.** The spec made them `Text` composables fitted with `TextMeasurer`. They are drawn by the bed's own canvas with the same fitting (`fitName`, a binary search over prefixes ending in a literal "..."). That keeps one node per bed and still crisp text. The tag strip sits above the bed's bounds, which draw outside their node unclipped.

**One gesture detector.** `detectYardGestures` handles tap, pan and pinch in a single `awaitEachGesture`, so they can't fight. A touch inside touch slop is a tap at its start. Long press and bed drag join it in the edit PR.

**Zoom limits.** The smallest zoom is the one that shows all beds plus 1 ft, so the user can't lose the yard; the largest is 72dp per foot (the v1 square size). `YardViewport.configure` takes the beds' bounds and the room the controls need, and computes both ends together so the insets used for the minimum and for fitting can't disagree.

**First fit.** The map frames the beds once, without animation, the first time it has a size and beds. An empty yard resets that, so the first bed added is framed.

**Add bed.** New beds go to the free spot nearest the middle of the map (`findOpenPlacement`), and the form is part of the single `Overlay`. Width counts columns and length counts rows, so a 4 × 8 bed is the v1 8-row, 4-column bed. If the repository refuses (20 beds), the sheet shows the message; the dedicated limit notice arrives in PR 4.

**View model split.** The v1 planting form logic moved unchanged into `PlantingEditor`, which the view model delegates to, so neither file nears the 300-line limit.

## 2026-12-05: Multi-bed data layer (schema v2)

Implements the [multi-bed tech spec](tech-spec-multi-bed.md). Decisions made while building it:

**Fresh-start migration.** `Migration(1, 2)` deletes plantings, crops and beds, then drops and recreates `beds`. `fallbackToDestructiveMigration` would also work but stays banned, and an explicit migration is covered by a test that opens a v1 database and validates it against the v2 schema.

**Migration test builds v1 by hand.** The spec called for Room's `MigrationTestHelper`, but in Room 2.8.5 it can't create a database under Robolectric (its driver rejects the resolved file path). The test instead builds a v1 database from the committed `1.json` and opens it through `Room.databaseBuilder` with the real migrations, which makes Room validate the result against the v2 entities. Same coverage, no extra dependency.

**Free-spot search has no flush fallback.** The spec's second pass (flush placement when no gapped spot exists) can't trigger, because the yard has no edge and at most 19 other beds exist, so a spot with a 1 ft gap always turns up. The search is one gapped pass over expanding rings. Alternative: keep the fallback as insurance; rejected as dead code.

**Search centers the new bed on the target.** `findOpenPlacement` treats `near` as where the bed's center should land (the viewport center), so a new bed appears around the middle of the screen instead of hanging off it.

**Exceptions for state, not input.** Too many beds, overlap and a non-empty bed throw `IllegalStateException` subclasses, like `SquareOccupiedException`, because they depend on what is in the yard. Bad sizes, blank names and out-of-range coordinates throw `IllegalArgumentException` from the repository and the `BedEntity` guards.

**Removal outcome as an enum.** `removeBed` returns `BedRemoval.Deleted` or `Archived` so the UI can say which happened. A bed with no planting rows at all is deleted; any history, even all cleared, archives it.

## 2026-12-05: Bed grid screen (v1)

The approved [mockup](https://claude.ai/artifact/4NLRTsJ5EweDXj412C7iDM) is the spec. Its Tweaks panel was for review only, so per-crop color is always on.

**Screen state.** `BedViewModel` owns everything on screen, including which sheet or dialog is open (`Overlay`). One state object means the grid's selected outline, the sheet and the form can't disagree. The sheets' dozen callbacks are grouped in `BedOverlayCallbacks` so `BedScreen` stays readable.

**Crop colors.** A crop's tint is picked by its id from an 8-color palette (`GardenColors.cropTint`). Ids never change, so a crop keeps its color for life, and the first eight crops all differ. Hashing the name was the alternative, but it can give two crops in the same bed one color. `Planting` carries `cropId` for this. *Replaced on 2026-12-07 by the Garden Patch restyle: a crop's color is now the wash of its drawing, picked by name.*

**Today.** Read from an injected `Clock` and re-read when the screen resumes, so day counts and planned squares are right past midnight.

**Theme.** A fixed light palette from the mockup, with no dynamic color or dark mode in v1. The wood, soil and crop tints are designed against that background.

**Grid size.** Squares are up to 72dp and shrink so the whole 8x4 bed fits without scrolling.

**Clearing a planned planting.** The data layer rejects a removal date before the planting date, so the clear dialog starts at the later of today and the planting date, and its date picker blocks earlier dates.

## 2026-12-05: Code conventions and CI enforcement

Conventions live in `docs/code-style.md`, and `CLAUDE.md` imports them so every coding session loads them. CI fails on formatting (Spotless + ktlint 1.8 with the `io.nlopez` Compose rules), Android lint warnings, and Kotlin compiler warnings. Machine-checkable rules are checked by machines, so review can focus on design.

detekt isn't used. Its stable 1.x line targets Kotlin 2.0 and 2.x is still alpha, so it would add a second rule set that lags the compiler. File and function size limits are review rules for now. Revisit when detekt 2.0 is stable.

A bed's size was renamed from `widthSquares`/`lengthSquares` to `rowCount`/`columnCount` so the table, model and UI use one vocabulary. Schema v1 was edited in place because no build with data has shipped. From the first install on, schema changes need migrations.

## 2026-12-05: Data layer design (v1)

**Tables.** `beds`, `crops`, `plantings`, as in the PRD. Squares have no table; a planting's bed, row and column identify its square. A bed's size is `rowCount` × `columnCount`; rows and columns are zero-based; the default bed is 8 rows by 4 columns. Foreign keys use RESTRICT, so deleting a bed or crop can never silently delete planting history.

**One active planting per square.** SQLite supports partial unique indexes (`WHERE removedDate IS NULL`), but Room can't declare them, and Room's schema check after a migration fails on any index it didn't create. Instead, `plantings` has an `activeMarker` column: `1` while the crop is in the ground, `NULL` once removed. A normal unique index on (bed, row, column, activeMarker) allows unlimited history per square but only one active planting, because SQLite treats NULLs as distinct. The entity derives the marker from `removedDate` and rejects inconsistent values, so the two can't drift. The repository also checks occupancy first so the UI gets a clear `SquareOccupiedException`.

**Dates.** Stored as ISO-8601 text (`2026-04-15`) via a `LocalDate` converter. No time or zone, so nothing shifts; text sorts correctly and is readable when debugging.

**Crop names.** Input is trimmed and internal whitespace collapsed. A separate `normalizedName` column (lowercased) has a unique index and drives matching, so "Tomato", " tomato" and "TOMATO" are one crop. The first spelling entered is the one displayed. Variety gets the same cleanup, and a blank variety is stored as null.

**Autocomplete.** Crop suggestions only include crops used by at least one planting, so a corrected typo drops out without needing a delete feature. Variety suggestions are scoped to the chosen crop and deduplicated case-insensitively.

**Validation in the repository.** Row and column within the bed, plant count at least 1, crop name not blank, removal date not before planting date, no clearing twice. Invalid input throws `IllegalArgumentException`. Future planting dates are allowed (they mean "planned").

**Migrations.** Schema JSON for every version is committed under `app/schemas`, and CI fails if the build produces a schema that isn't committed. Each version bump adds a `Migration` to `GardenDatabase.MIGRATIONS` plus a migration test. The builder never calls `fallbackToDestructiveMigration`.

**Tests.** Local JVM tests with Robolectric and an in-memory Room database, run in CI with `testDebugUnitTest`. No emulator needed.

**Room for later features.** Harvest dates and rotation attach to `crops` (days to harvest, plant family). Seed inventory is a new table keyed by crop and variety. Yield is a harvest table referencing a planting. Multiple beds already work at the data level. None of these needs changes to existing columns.

## 2026-12-05: One crop type per square in v1

Each one-foot square holds a single crop type plus its planting date. This matches how square-foot gardening is usually laid out and keeps the data model simple. Multiple crops per square (interplanting) can come later if we need it.

## 2026-12-05: Native Android in Kotlin, no cross-platform

This is a personal app and everyone using it is on Android. iOS might come up months or years from now, and if it does we'll deal with it then. Kotlin + Jetpack Compose is the standard Android stack and avoids the overhead of a cross-platform framework.

## 2026-12-05: Room for local storage

Garden data lives on the device. Room is the standard Android persistence library and works well with Compose and Kotlin coroutines. No backend or sync for now.
