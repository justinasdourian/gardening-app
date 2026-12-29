# Code style

Code should be easy for the next reader to change, who may be us in a year. Every rule follows from that. CI checks what a machine can, and review enforces the rest.

## Glossary

[The glossary](glossary.md) gives the one name for each concept. Add a new concept there before it shows up in code.

## Naming

- Names say what a thing is or does. Avoid `Manager`, `Helper`, `Util`, `Data` and `Info` suffixes. Use only standard abbreviations (`id`, `db`, `ui`).
- Booleans read as questions: `isPlanned`, `canSave`, `hasError`.
- Composables are nouns (`PlantingFormSheet`). Event callbacks are `onX` (`onSave`, `onBedClick`).
- Constants are `UPPER_SNAKE_CASE` in a companion or at top level. Compose dimension constants are `PascalCase` private vals.

## Structure

- `data/` holds Room entities, DAOs, the database and the repositories. The UI uses only repositories, `Models.kt` and pure helpers, never entities or DAOs.
- `shared/` is both phones' code ([iOS](decisions/ios.md)): data, rules, screens, text, fonts and drawings.
- `app/` is the Android shell, with the splash, alarms, notifications, CameraX and ML Kit. `iosApp/` is the iPhone's.
- In `shared/`, `ui/app/` is the app shell, `ui/components/` what features share and `ui/theme/` colors and type.
- `ui/<feature>/` has one package per feature. Each feature has:
  - `<Feature>Route`, the only composable that touches the view model.
  - `<Feature>Screen`, which is stateless and takes state and callbacks.
  - `<Feature>ViewModel`.
  - `<Feature>UiState`, the state classes the screen renders.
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
