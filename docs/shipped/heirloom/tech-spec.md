# Tech spec: Heirloom rebrand

Status: Shipped · Owner: Justin · Last updated: 2026-12-11 · Review doc: [Heirloom rebrand: tech spec](https://claude.ai/artifact/VYasRGi6YACyKCTA95Kt9r)

## Summary

The app becomes Heirloom. This spec ships the approved [brand package](https://claude.ai/artifact/D7LM9gfysZDMhzQPehWSum): the name, a new adaptive launcher icon, an animated system splash, a one-time welcome on first launch, and a 700 weight cap. The motion follows the FirstRun and Splash artboards on the [logo canvas](https://claude.ai/artifact/NJ7nm8UPewEZVAGFJAhTGF), whose source is in [design/heirloom](design/FirstRun.dc.html). The design system is [design-system.md](../../design-system.md).

There is no schema change. Four build PRs, each shippable on its own, on the feature branch `claude/project-thread-sq9wsp`.

## What stays the same

- **Package id `com.gardeningapp`.** Changing it makes Heirloom a different app to Android, so 1.0.0 couldn't upgrade to it.
- **Release keystore and key alias `garden-patch`.** The alias is internal. Renaming it means re-exporting the key into Actions secrets for no user benefit.
- **Code names that mean the garden, not the brand**: `GardenApplication`, `GardenTheme`, `GardenApp`, `GardenRepository`. They name the subject, which hasn't changed. The theme style `Theme.GardenPatch` is the old brand name, so it becomes `Theme.Heirloom`.
- Room schema v3, crop icons, colors, layouts and in-app copy.

## 1. Name and repo surfaces

| Place | Change |
| --- | --- |
| `app_name` in `strings.xml` | "Heirloom" |
| `themes.xml`, manifest | `Theme.GardenPatch` → `Theme.Heirloom` |
| `README.md` | Title and copy say Heirloom; `packet.svg` as the hero image |
| `NOTICE` | Heirloom; the name, mark and wordmark aren't licensed for other apps. One line noting the wordmark is drawn from Sacramento (OFL 1.1) and the font isn't shipped |
| `release.yml` | Release title "Heirloom X.Y.Z" |
| `create-release-key.ps1` | Header comment says Heirloom. Alias and env var names stay, with a comment saying why |
| `docs/design-system.md` | The edits listed in the brand package (docs PR) |

The brand SVGs are committed as masters under `docs/brand/heirloom/`, so the README and future store art have one source.

## 2. Launcher icon

- `ic_launcher_foreground.xml`: the mark placed as in `launcher-icon-preview.svg` (54 × 50 at x 27, y 29 in the 108 dp canvas, inside the 66 dp safe zone).
- Background: a color resource, Green Zebra tint `#EAF3D9`, replacing white.
- `ic_launcher_monochrome.xml`: the silhouette with the calyx cut out, for themed icons.

Two things in the SVGs don't convert to VectorDrawable, so the builder fixes them by hand after Android Studio's import:

1. **The calyx** is drawn with `scale(1 0.62)` and a non-scaling stroke. Bake the scale into the path coordinates and keep the 2.4 stroke.
2. **The monochrome mask.** VectorDrawable has no masks. Flatten it to one path with the calyx as an `evenOdd` hole.

Check: screenshot the icon at 48 dp and 192 dp next to the SVG, plus the themed version.

## 3. Weight cap at 700

- `Type.kt`: `headlineLarge` (screen title) goes from ExtraBold to Bold, and the ExtraBold font entry goes.
- `CropIcon` and `YardBed` (letter seal) and `HistoryScreen` (year headings) switch to Bold.
- Delete `gabarito_extrabold.ttf`.
- A JVM test asserts every `Typography` style is 700 or lighter. With the file gone, a stray `ExtraBold` at a call site still renders from the Bold file, so the cap holds even if one slips through.

## 4. Splash

**Library.** Add `androidx.core:core-splashscreen` at its latest stable version, checked at build time. It gives one theme for Android 8 to 16, plus the hold and exit hooks below. The alternative, platform attributes in `values-v31` only, leaves Android 8–11 on today's blank white window and needs two code paths.

**Theme.** `Theme.Heirloom.Starting` (parent `Theme.SplashScreen`) is the manifest theme:

- Background Blush `#FFF7F3`, icon background `#EAF3D9`.
- Animation duration 700 ms; `postSplashScreenTheme` is `Theme.Heirloom`.
- Icon: in `values-v31`, the animated drawable below. In base `values`, the still launcher foreground. The compat library shows an animated icon's first frame on older Android, and that frame is a tomato with no calyx.

**Animated icon.** An `AnimatedVectorDrawable` built on the launcher foreground, so the splash and home-screen icon match exactly. The calyx and stem sit in one group, pivoted on the calyx center. After 250 ms it scales 0 → 1.18 over 315 ms, then 1.18 → 1 over 135 ms. It ends at 700 ms.

**Hold.** The system drops the splash at the app's first frame, often about 300 ms in, which would cut off the pop. `MainActivity` keeps it up until the yard's first load has finished and 700 ms have passed. `YardRoute` reports the load through a new `onLoaded` callback, the same shape as `onEditingChange`. Cost: cold start can't be shorter than 700 ms. The builder records cold start before and after with `am start -W` in the PR.

**Exit.** The splash fades out over 300 ms on every launch. One path is simpler than a fade only before the welcome, and a cut looks abrupt either way.

**Reduced motion.** With animations off, Android jumps the icon to its end state, so the calyx just appears. The 700 ms floor drops away and only the load holds the splash.

## 5. First-launch welcome

Approved behavior: on first launch only, the empty yard shows without the red header. The mark fades in (300 ms), "heirloom" writes on (1.4 s), and "Start your yard" with its button rises in (450 ms). A tap skips to the end. The header appears once the first bed is added.

### Remembering it played

A "has seen welcome" flag in Preferences DataStore (`androidx.datastore:datastore-preferences`), exposed through `GardenRepository` as `hasSeenWelcome: Flow<Boolean>` and `suspend fun markWelcomeSeen()`. Auto Backup covers DataStore's files, so a restored phone doesn't replay it.

Alternatives considered:

- **A Room table.** That's schema v4, a migration and a migration test for one boolean.
- **SharedPreferences.** It reads from disk synchronously on first access, and Android steers new code to DataStore.
- **No flag: welcome while no bed has ever existed.** That replays it on every launch until a bed is added, which contradicts "plays once per install".

### Who sees it

`YardViewModel` decides once, on the yard's first load: welcome if the flag is unset and there are no active beds. It sets the flag on that same load either way. So anyone upgrading from 1.0.0 never sees the welcome, even if they later remove every bed.

`YardUiState.isWelcoming` stays true until the first bed exists, then stays false for the rest of the process. Removing every bed later shows today's empty yard with its header. Rotation keeps the view model. If the process dies mid-welcome, the flag is already set and the next launch shows the normal empty yard.

### UI

- **`WelcomeYard`** (new, `ui/yard`, stateless) replaces `EmptyYard` while welcoming. It's not a card: the mark at 120 × 110 dp, the wordmark 240 dp wide, then the existing "Start your yard" title, body and button strings. The mark and wordmark are one TalkBack node, "Heirloom". The column scrolls if large text makes it taller than the screen.
- **Header.** `YardScreen` skips `YardHeader` while welcoming, and status bar icons stay dark on the white yard.
- **Tab bar stays.** The prototype frame doesn't draw one, but hiding navigation on the first screen goes past what was approved.
- **Assets.** `heirloom_mark.xml` and `heirloom_wordmark.xml` are VectorDrawables from the brand SVGs. The wordmark's long paths trip lint's `VectorPath` check, so `lint.xml` gets a file-scoped exception with its reason: it's drawn once per install.

### Motion

- A pure `WelcomeTimeline` maps elapsed time to mark alpha, write fraction and rise fraction, and has JVM tests. Mark 0–300 ms, write 200–1600 ms, rise 1800–2250 ms.
- The write-on clips the wordmark from the left (`drawWithContent` + `clipRect`), eased with `CubicBezier(0.45, 0.05, 0.35, 1)`. A true pen-stroke version can replace this later without changing anything else.
- The rise is alpha plus a 12 dp lift.
- The timeline starts when the splash begins its exit, not at first composition, so it doesn't play hidden behind the splash. `MainActivity` passes that moment down the same way as `onLoaded`.
- A tap anywhere snaps to the end. After the end, taps pass through to the map. The button works from the moment it starts to rise. Before that, it's left out of the accessibility tree.
- **Reduced motion** snaps the timeline to its end. The existing animator-scale check moves from `SquareMotion` into `ui/components` as `rememberIsReducedMotion()`, and both use it.

## Test plan

**JVM**

- `WelcomeTimeline` at 0, 300, 1600, 2250 ms and past the end.
- Every `Typography` style is 700 or lighter.

**Robolectric: repository**

- The flag is false on a fresh install and true after `markWelcomeSeen`.
- It survives a new repository instance on the same file.

**Robolectric: `YardViewModel`**

- New install with an empty yard → welcoming, and the flag is set.
- Flag set, empty yard → normal empty yard.
- No flag, beds exist (upgrade) → not welcoming, and the flag is set.
- Welcoming, add-bed sheet canceled → still welcoming.
- Welcoming, first bed added → not welcoming.
- After the welcome, every bed removed → normal empty yard with header.

**Compose UI**

- The welcome shows no "My garden" header.
- A tap skips to the end, and "Add your first bed" works at once.
- The normal empty yard shows the header and the empty-yard card.
- Reduced motion shows the end state at once.

**On the Pixel** (`verify-on-phone`)

- Fresh install: pop, fade, welcome, add a bed, header appears. Relaunch goes splash → garden.
- Upgrade over a build with beds: no welcome; new icon and label; themed icon on.
- Animations off: nothing moves, nothing is missing.
- Largest font: the welcome fits or scrolls.
- Cold start time before and after.

Android 8–11 shows a still splash. The builder checks it on an Android 11 emulator on the Lenovo if one is set up, and says so in the PR if it isn't.

## Build sequence

Each PR branches from the feature branch and merges back into it. The designer signs off each one from phone screenshots. The feature branch merges to `main` with Justin's OK once all four are in.

1. **Name, icon and repo surfaces.** Sections 1 and 2, brand SVG masters, and the `decisions.md` entry.
2. **Weight cap.** Section 3. Independent of PR 1.
3. **Splash.** Section 4.
4. **Welcome.** Section 5, after PR 3, since it starts on the splash's exit.

On approval, the docs PR to the feature branch holds:

- This spec as `docs/shipped/heirloom/tech-spec.md`.
- The `design-system.md` edits.
- The `design-decisions.md` entry.
- The canvas source under `docs/shipped/heirloom/design/`.
- The backlog sync.

There's no PRD for this feature. The brand package stands in, and the spec links it.

## Decisions logged

These go in `docs/decisions/` in PR 1:

- Keep the package id, key alias and the garden-named classes.
- Rename the theme style.
- Use `core-splashscreen`.
- Hold the splash to 700 ms.
- Store the welcome flag in DataStore, and set it on first load.
- Use a clip reveal for the write-on.

## Open questions

None for Justin. The designer confirms three calls on the phone at sign-off: the tab bar staying during the welcome, the 300 ms fade on every launch, and the wordmark at 240 dp.
