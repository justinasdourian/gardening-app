# Code style

Code should be easy for the next reader to change, and that reader may be us in a year. Every rule here follows from that. If a machine can check a rule, CI checks it. The rest is enforced in review.

## Glossary

One name per concept, used the same way from the database to the UI. A new concept is added here before it shows up in code.

| Term | Meaning |
| --- | --- |
| Bed | A raised bed, laid out as a grid of one-foot squares. Its size is `rowCount` × `columnCount`. |
| Crop | A kind of plant in the user's catalog, such as "Tomato". |
| Variety | An optional cultivar name for a planting, such as "Cherokee Purple". |
| Crop family | The drawings of one kind of crop: a plain one, and others a variety picks. |
| Planting | One crop in one area, from `plantedDate` until `removedDate`. It is *active* while `removedDate` is null. |
| Area | A planting's rectangle inside its bed: `left`, `top`, `width` and `height` in whole eighths of an inch (96 to the foot), in bed coordinates before rotation. Edges shared with a neighbor don't overlap. Sides are at least 16 units (2 in). |
| Sowing | How a crop went in: *Sown* (scattered as seed) or *Planted* (set out as plants). The crop remembers the method last saved. |
| Sown | A planting whose `sowing` is `SOWN`. It has no `plantCount`. |
| Planted | A planting whose `sowing` is `PLANTED`. It has a `plantCount` of at least 1. |
| Zoom to bed | Framing one bed on the map as large as it fits, by tapping its name, or its ground while zoomed out. It is a shortcut, never a zoom limit: pinching goes on to one foot across the screen. |
| New planting | The outline of a planting being sized on the map, before Next opens its form. |
| Planned | An active planting not yet marked planted (`isPlanned`), whatever its date. |
| Yard | The one map of all active beds. It is an unbounded grid of one-foot cells; x grows right and y grows down, in feet, and may be negative. The app calls it the *garden*. |
| Footprint | The rectangle of yard cells a bed covers. Odd quarter turns swap its width and height. The bed's wood frame is drawn just outside it. |
| Placement | A bed's yard position (`yardX`, `yardY`, its footprint's top-left corner) and `quarterTurns` (clockwise 90° turns, 0 to 3). |
| Archived | A removed bed that had planting history. It has an `archivedDate`, is off the map and doesn't count toward the 20-bed limit. A bed is *active* while `archivedDate` is null. |
| Clear | To end a planting by setting its `removedDate`. Rows are never deleted. |
| Cancel a plan | Clearing a planned planting. The UI calls it this because a planned crop never went in the ground. Its `removedDate` is its `plantedDate` and it is flagged `isCanceled`. |
| Notes | The gardener's free text on a planting (`notes`), up to 5,000 characters, counted in Unicode code points. |
| Canceled | A planned planting that was canceled before it went in the ground (`isCanceled`). It never appears in History, and its notes are read-only. |
| History | The list of every planting that has gone in the ground by today, growing or cleared, in any bed, newest planted first. It is about the plant, not the bed. |
| Packet | One packet of seed in the inventory: a crop, an optional variety, year, count and source, and how much is left. |
| Amount | How much of a packet is left: Full, Some, Low or Empty. |
| Used up | A packet whose amount is Empty. It stays in the inventory but isn't offered for planting. |
| Planted from | A packet a planting in the ground came from: linked, not canceled, planted on or before today. Only these block deleting a packet. |
| Scan | Reading a packet's two sides with the camera to fill in the packet form. |
| Growing info | What a packet says about growing its seed: days to maturity, days to emerge, planting depth and spacing. |
| Days to maturity | Days from planting until the packet expects a crop, one number or a range. |
| Days to emerge | Days until the seed comes up, one number or a range. The app says *days to sprout*. |
| Ready date | The packet's estimate of when a planting will be ready: its planted date plus days to maturity. |
| Reminder | One thing to do for a planting (plant, harvest, thin, fertilize or her own), with its timing and what she did about it. |
| Round | One occurrence of a repeating reminder. An unmarked round gives way to the next. |
| Usual timing | Her default days for a built-in reminder type, used for new plantings. |
| Dismissed | Taken out of To do by Clear reminders, without being marked done. |
| Harvesting | A planting she has started picking from, by logging a harvest or tapping Start harvest. |
| Harvest | One logged picking: a day and optional details. |
| Harvest animation | What plays after a harvest is logged: the basket filling, or a pop. |
| Place | A harvest's position among all she has logged, in the order logged, from 1. It picks the animation. |
| Pop | A harvest animation with no basket: the crop jumps out of its bed. |
| Harvested | A cleared planting's harvest, from its start to the day it came out. |

## Naming

- Names say what a thing is or does. Avoid `Manager`, `Helper`, `Util`, `Data` and `Info` suffixes. Use only standard abbreviations (`id`, `db`, `ui`).
- Booleans read as questions: `isPlanned`, `canSave`, `hasError`.
- Composables are nouns (`PlantingFormSheet`). Event callbacks are `onX` (`onSave`, `onBedClick`).
- Constants are `UPPER_SNAKE_CASE` in a companion or at top level. Compose dimension constants are `PascalCase` private vals.

## Structure

- `data/` holds Room entities, DAOs, the database and the repositories. The UI uses only repositories, `Models.kt` and pure helpers, never entities or DAOs.
- `shared/` is code for both phones ([iOS](decisions/ios.md)): `data/`, the reminder rules, the packet parser, every screen but scanning, and all text, fonts and drawings. `commonMain` is plain Kotlin, and `androidMain` and `iosMain` hold what differs. `AppContainer` holds what each phone's app hands the screens.
- `app/` is the Android shell: the manifest, `MainActivity`, `GardenApplication`, the splash, alarms, notifications and scanning (`ui/scan/` and `data/scan/`).
- `iosApp/` is the iPhone shell: a little Swift, its `Info.plist`, `project.yml` for XcodeGen and the simulator test.
- In `shared/`'s `ui/`, `app/` holds the app shell: the tab bar and which tab is showing.
- `ui/<feature>/` has one package per feature. Each feature has:
  - `<Feature>Route`, the only composable that touches the view model.
  - `<Feature>Screen`, which is stateless and takes state and callbacks.
  - `<Feature>ViewModel`.
  - `<Feature>UiState`, the state classes the screen renders.
- `ui/components/` holds composables used by several features, and `ui/theme/` the colors, type, spacing and shapes.
- Screen tests are in `shared/`: `commonTest` for plain logic, `androidHostTest` for the rest. Tests that need the Android app, such as scanning and the splash, stay in `app/`.
- One public class or composable per file, with the file named after it. Private helpers live in the file of their only user.
- Soft limits are 300 lines per file and 40 lines per function. Past either, split first. Keep it whole only if splitting hurts readability, and say why in the PR.

## Comments and docs

- Add KDoc to a public declaration when its name doesn't tell the whole story: units, ranges, nullability meaning, or what it throws. Skip KDoc that repeats the name.
- Inline comments say *why*, never *what*. If code needs a comment to explain what it does, rename or restructure it.
- Design decisions that had alternatives go in `docs/decisions/`, newest first. Code links to the entry in one line and doesn't copy it.
- README, decisions and this file are updated in the same PR as the code they describe.

## Kotlin

- No `!!` in app code. Use `?:`, `requireNotNull(x) { "why" }`, or restructure so the compiler knows. `!!` is fine in tests.
- Prefer `val`, immutable `data class`es, and `sealed interface` for closed sets of states.
- Prefer operators and Kotlin idioms: `a <= b`, `list.isEmpty()`.
- Dates use `kotlinx-datetime`; date text goes through `ui/components`.
- Validate at boundaries with `require` (bad arguments) and `check` (bad state). Users never see the messages.
- Public functions with non-obvious return types declare them.
- No dead code, commented-out code, or parameters "for later". Add them when there is a caller.

## Compose UI

- State is hoisted. Only the `Route` collects view model state. Everything below takes plain state and `onX` callbacks, so it can be previewed and tested in isolation.
- Every public composable that emits UI takes `modifier: Modifier = Modifier` as its first optional parameter and applies it to its root.
- Styling comes from the theme: `MaterialTheme.colorScheme`, `MaterialTheme.typography`, the app's extra colors (such as soil and bed frame), and `Spacing`. Outside `ui/theme`, there are no hex colors or `.sp` values. A one-off component dimension is a named private constant, not an inline number.
- User-facing text lives in `shared/src/commonMain/composeResources/values/strings.xml`, with `<plurals>` for counts. Placeholders are numbered (`%1$s`). View models expose `StringResource` ids or small sealed types for messages, never exception text.
- Every screen and component has a `@Preview` with realistic data.
- View models expose one `StateFlow<…UiState>` and public action functions. There are no test-only or `internal` copies of actions.

## Tests

- Test names are sentences in backticks: ``fun `clearing a square keeps its history`()``.
- Separate arrange, act and assert with blank lines. Move repeated setup into small, well-named helpers in the test class.
- Test through the public API only. To wait for async work, wait for the state it produces.
- Use `kotlin.test` assertions (`assertEquals`, `assertFailsWith`, `assertContains`).
- Pure logic gets plain JVM tests. Room and view models get Robolectric tests with an in-memory database. UI interactions get Compose UI tests.
- Every bug fix comes with a test that fails without it.

## Enforcement

CI fails the build on any of these:

| Check | Fix locally |
| --- | --- |
| Formatting and Compose rules (Spotless + ktlint, `android_studio` style, 120-character lines, `io.nlopez` Compose rules) | `./gradlew spotlessApply` |
| Android lint, with warnings as errors (exceptions and reasons in `app/lint.xml`) | `./gradlew lintDebug` |
| Kotlin compiler warnings, as errors | Fix the warning |
| Unit tests | `./gradlew testDebugUnitTest` |
| Room schema JSON committed | Commit `shared/schemas` |
| Docs layout: every doc indexed, links resolve, size budgets (see `CLAUDE.md`) | `python3 scripts/check-docs.py` |

Suppressing a check (`@Suppress`, a `lint.xml` entry, or a ktlint disable) needs a one-line comment saying why.
