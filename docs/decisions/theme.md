# Theme and brand engineering decisions

How the visual design system and brand are built: theme, icons, fonts, launcher, splash. Newest first. Each entry records what we decided and why, so we don't relitigate it. Other areas: [decisions index](README.md).

## 2026-12-26: The iPhone's launch layer

An iPhone's launch screen is a still picture, so `LaunchedApp` draws the same picture over the app, pops the calyx on, and fades once the yard has loaded. It shares `isSplashDone` with Android, and holds a notification's planting until it is gone, since a sheet would open over it. Rejected: an animated `LaunchScreen` storyboard, which iOS doesn't allow.

## 2026-12-24: 439 crop drawings

From the [crop drawings tech spec](../shipped/crop-drawings/tech-spec.md), which changes no data. It replaces the restyle's name matching below.

- **The drawings are one JSON file in `shared/`'s resources,** one drawing per line, read with `kotlinx-serialization` since [iOS PR 5](ios.md). It is the only source for drawings, names and washes. Kotlin source like the first 16 would be thousands of lines nobody reads.
- **`CropDrawings.get` loads once;** `MainActivity` starts it behind the splash, so the first frame rarely parses it. Loading in `GardenApplication` would also run for every reminder notification.
- **`variety` is a required parameter of `CropIcon`,** so the compiler finds every caller.
- **The map draws each icon from a bitmap,** kept by drawing and pixel size in a 16 MB cache. Panning a bed of 100 lantanas as vectors took over 100 ms a frame on the Pixel 9 Pro XL. Rows and sheets still draw vectors.
- **Matches are cached by crop and variety** and never stored: an unknown name is compared with every known one, and a stored drawing would go stale with the next set.

## 2026-12-11: Heirloom rebrand

From the [Heirloom tech spec](../shipped/heirloom/tech-spec.md). The rebrand changes no data.

- **The package id `com.gardeningapp` stays** (until [the rename](move.md)). Changing it makes Heirloom a different app to Android, so 1.0.0 couldn't upgrade to it.
- **The release key alias `garden-patch`, its keystore and its secrets stay.** The alias is internal. Renaming it means re-exporting the key into Actions secrets for no user benefit.
- **Classes named for the garden keep their names** (`GardenApplication`, `GardenTheme`, `GardenApp`, `GardenRepository`): they name the subject, which hasn't changed. The theme style `Theme.GardenPatch` was the old brand name, so it is now `Theme.Heirloom`.
- **The launcher icon's calyx has its 0.62 squash baked into its points,** and the monochrome layer is one path with the calyx notched out of the outline, because VectorDrawable has no scale-on-a-path or masks. The brand SVGs stay the masters in `docs/brand/heirloom/`.
- **The splash uses `core-splashscreen`, held to 700 ms.** One theme (`Theme.Heirloom.Starting`) covers Android 8 to 16; platform attributes in `values-v31` alone would leave 8 to 11 on a blank white window and need two code paths. The system drops the splash at the first frame, which would cut off the icon's pop, so `MainActivity` holds it until the yard has loaded and 700 ms have passed (the floor is skipped when animations are off). It waits only on a cold launch: a recreated activity (rotation, dark mode, process death) is released at once, since the restored tab may never load the yard. Android 8 to 11 show the still launcher foreground, because the compat library shows an animated icon's first frame, a tomato with no calyx. The splash fades out over 300 ms on every launch: one path is simpler than fading only before the welcome, and a cut looks abrupt either way.
- **The welcome flag lives in Preferences DataStore, behind `GardenRepository`, and is set on the yard's first load.** A Room table would be schema v4 and a migration for one boolean; SharedPreferences reads from disk synchronously; "welcome while no bed has ever existed" would replay on every launch until a bed is added. The view model decides once, on first load: welcome if the flag is unset and there are no beds, and the flag is set either way, so an upgrader never sees it, even after removing every bed. The welcome lasts until the first bed exists. The yard reports as loaded only once this is decided, so the splash never lifts onto a header that then disappears.
- **The wordmark writes on as a clip reveal from the left, over the wordmark VectorDrawable.** A true pen-stroke version can replace it later without changing anything else. The mark reuses the existing `HeirloomMark` composable at 120 x 110 dp, not a second VectorDrawable. A recreated activity shows the welcome's end state instead of replaying it.

## 2026-12-06: Garden Patch restyle

From the [restyle tech spec](../shipped/restyle/tech-spec.md). The restyle changes no data.

- **Gabarito ships as five static TTFs** in `shared/src/commonMain/composeResources/font`. Downloadable Google Fonts were rejected because they need Play services, load late and break previews. One variable font would be smaller, but weight handling is less predictable in previews and Robolectric.
- **Crop icons are path layers drawn by our own `drawCrop`.** Vector drawables can't dash a stroke for planned crops, can't drop detail layers at small sizes and don't draw on the yard canvas.
- **A crop finds its drawing by exact name, plural, last word, then a short alias list.** Exact match only would give "Cherry tomato" and "Peas" letter seals.
- **The app keeps `com.gardeningapp`** under the new name (until [the rename](move.md)). A new `applicationId` installs as a second app and leaves the garden behind.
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
