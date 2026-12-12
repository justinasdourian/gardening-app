# Tech spec: Garden Patch restyle

Status: Shipped, then partly replaced by the [Heirloom rebrand](../heirloom/tech-spec.md) · Owner: Justin · Last updated: 2026-12-06 · Review doc: [Garden Patch restyle: tech spec](https://claude.ai/artifact/7y9PmXPnPVud7pqBmfUHMy)

## Summary

The restyle ships in five build PRs and changes no data: no schema change, no migration, no new repository calls. It renames the app to Garden Patch, adds the launcher icon, swaps the stock Material green for the Heirloom theme and Gabarito, and replaces first-letter squares with drawn crop icons.

**Inputs.** The approved system in [design-system.md](../../design-system.md) and its source in [design/visual-identity](design/Foundations.dc.html), and the [Heirloom canvas](https://claude.ai/artifact/TQJUvtwttARkcTs1wuWzKS). Where the prose and the canvas differ, the canvas wins and the designer fixes the prose.

**In scope.** Colors, type, shapes and spacing; the Roma header on the Garden screen only; pill buttons and tags; fields, bottom tabs and the toast; the calyx before bed names; crop icons on bed squares, sheets and History rows, with a letter seal for other crops; the planned crop as a dashed sketch on soil; the empty yard; the app icon; the rename; the plant, clear and sheet motion.

**Not in scope.** Dark mode, Play Store assets and any change to what the app does. The package and `applicationId` stay `com.gardeningapp`.

## Theme

Every screen picks up the new look through `ui/theme`, so most of the restyle is token changes, not screen code. Outside `ui/theme` there are still no hex colors or `.sp` values.

**Colors.** `GardenColorScheme` maps the Heirloom palette onto Material roles, so stock components restyle without per-call colors. `GardenColors` holds the rest.

| Token | Value | Where it goes |
| --- | --- | --- |
| Paper | `#FFFFFF` | `background`, `surface`, sheets |
| Ink | `#2A1A22` | `onBackground`, `onSurface`, toast container |
| Plum Gray | `#5E4D56` | `onSurfaceVariant`, `outline` |
| Husk | `#F4EAE6` | `surfaceContainer*` (fields, search, pressed), count tag |
| Cherokee Purple | `#6B2D4A` | `primary` (main action, selection, focused field) |
| Roma | `#D63A22` | `GardenColors.header`, `destructive`, `error` |
| Brandywine tag | `#FCE0E6` / `#8A1F3C` | `secondaryContainer` (tab pill), planted-date tag |
| Green Zebra tag | `#EAF3D9` / `#3D5A12` | Growing tag |
| Blush | `#FFF7F3`, dots `#F3DED5` | Yard ground and map dots |
| Cedar | `#8B5A2B`, lip `#6A4320` | Bed frame and its hard lip |
| Soil | `#E7D7BF` | Empty and planned squares |
| Calyx green | `#5E8F2A` | The calyx mark |
| Sungold | `#F6A623` | Today marker |

`CropTint`, the eight-color `cropTints` rotation and `cropTint(cropId)` go away. A crop's square color now comes from its icon (see Crop icons).

**Type.** Gabarito ships as five static TTFs (400, 500, 600, 700, 800) in `res/font`, with its OFL license in `app/src/main/assets/licenses/`. `GardenTypography` sets Gabarito on every Material slot and maps the design roles: screen title 32/800 on `headlineLarge`, crop name 26/700 on `headlineSmall`, variety 17/500 on `titleMedium`, body 16/400 on `bodyLarge`, detail 14/400 on `bodyMedium`, button 16/600 on `labelLarge`, field label 14/600 on `labelMedium`. No italics anywhere.

**Shapes and spacing.** `MaterialTheme.shapes`: fields 14 dp, cards 16, large cards 18, sheet tops 26. Buttons and tags are full pills. `Spacing` gains `ExtraExtraLarge = 32.dp`.

**Edge to edge.** The Roma header runs under the status bar, so the Garden screen sets light status-bar icons and every other screen sets dark ones.

## Crop icons

One renderer draws every crop icon, on the yard canvas and in composables alike, so the bed, the sheets and History can't drift apart.

**Matching a crop to its drawing.** A pure function `CropArt.forName(cropName): CropArt?` in `ui/components`, JVM-tested. It matches on `CropNames.key`, so case and spacing don't matter, then tries:

1. The exact name: "Tomato".
2. The singular of a plural: "Tomatoes", "Peas", "Strawberries", "Radishes".
3. The last word: "Cherry tomato", "Bell pepper", "Snap pea", "Sweet corn", "Lacinato kale".
4. A short alias list: courgette to zucchini.

Anything else returns null and gets the letter seal. The seal's letter is the name's first code point, uppercased, so a name that starts with an emoji doesn't split in half.

**The drawing model.** Each crop is a `CropArt` with its name, its square wash color and a list of layers ported by hand from `CropIcon.dc.html`. A layer is an SVG path string on the 48 × 48 grid, parsed once into a `Path`, with a fill, a stroke width and a role: body, detail or highlight. Circles and ellipses are converted to path strings when ported.

**Colors.** The washes, line and seal colors come from the Crop icons table in [design-system.md](../../design-system.md): Ink line, white highlights, a wash per crop, Husk for any other crop, and a Gabarito 800 letter on a Blush seal.

**Drawing it.** `DrawScope.drawCrop(art, topLeft, size, isPlanned)` scales the 48 grid to the target size. Planted: fills, then Ink outlines. Planned: no fills and dashed Ink outlines, with the dash scaled to size. Under 28 dp, detail and highlight layers are skipped. The `CropIcon(cropName, isPlanned, size)` composable is a `Canvas` that calls the same function. The seal draws its rings and measures its letter with the yard's existing `TextMeasurer`.

**On a bed square.**

| Square | Background | Icon |
| --- | --- | --- |
| Empty | Soil | None |
| Planted | The crop's wash (Husk for the seal) | Full icon |
| Planned | Soil | Dashed sketch |
| Selected | Unchanged | 3 dp Ink ring, inset |

How much of the icon shows depends on the square's size on screen, per the zoomed-out rule in [design-system.md](../../design-system.md):

| Square on screen | Planted | Planned |
| --- | --- | --- |
| 28 dp or more | Wash and full icon | Soil and dashed sketch |
| 20 to 28 dp | Wash and icon without highlight or inner lines | Soil and simplified dashed sketch |
| Under 20 dp | Wash only | Soil with a 1.5 dp dashed inset outline in Plum Gray |

An empty square is plain soil at every size. The thresholds are named constants in `YardBedDrawing.kt`, replacing `LettersMinZoom`.

**Elsewhere.** `CropIcon` replaces `CropTile` in the planting sheet (64 dp), History details (72) and History rows (44). `cropInitial` moves into the seal. `CropInitialTextStyle` goes away. Square content descriptions don't change.

**Speed.** The yard draws every bed on every frame and doesn't cull off-screen beds. 20 full 10 × 10 beds is 2,000 icons at three to five paths each. The crop PR adds culling of beds outside the viewport and checks pinch-zoom on the Pixel 9 Pro XL with a full yard. If it stutters, the fallback is an `ImageBitmap` cache per crop, size bucket and planned state.

## App icon and name

The launcher shows "Garden Patch" with the tomato-and-calyx icon from the Foundations page. `app_name` becomes "Garden Patch". The package, `applicationId` and class names (`GardenTheme`, `GardenApp`) stay, because a new `applicationId` installs as a separate app and strands the existing garden and its backup.

The icon is an adaptive icon only, since `minSdk` is 26: `mipmap-anydpi/ic_launcher.xml` and `ic_launcher_round.xml`, each with a white background layer, a vector foreground (Roma tomato, Calyx green calyx) kept inside the 66 dp safe zone of the 108 dp canvas, and a monochrome layer for Android 13 themed icons. No PNGs. The `MissingApplicationIcon` line in `app/lint.xml` comes out. The Android 12 splash screen picks up the icon on white with no extra code.

## Build sequence

Five PRs, each branched from the feature branch `claude/project-thread-bjybdh` (PR 25) and merged back into it. Each one builds, passes the local check on the Lenovo and is checked on the Pixel before merge. PR 25 merges to `main` only when all five are in, with Justin's OK.

| PR | What ships | Main files | Sign-off |
| --- | --- | --- | --- |
| 1. Name and icon | "Garden Patch" label, adaptive and themed icon, lint suppression removed, decisions logged | `strings.xml`, `res/mipmap-anydpi`, `res/drawable`, `app/lint.xml`, `docs/decisions/` | Designer |
| 2. Theme | Gabarito, Heirloom color scheme and `GardenColors`, type roles, shapes, spacing, status-bar icons | `ui/theme`, `res/font`, `MainActivity` | Designer |
| 3. Crop icons | `CropArt` and its 16 drawings, the seal, `CropIcon`, bed squares, sheets and History rows, bed culling | `ui/components`, `ui/yard/YardBedDrawing.kt`, `ui/planting`, `ui/history` | Designer, architect |
| 4. Garden screen | Roma header with "My garden" and the summary, bottom tabs with the Brandywine pill, calyx before bed names, Ink toast, empty yard, edit-mode colors | `ui/yard`, `ui/app` | Designer |
| 5. Sheets, History and motion | Pill buttons (one filled purple, red only to end something), tags, Husk fields, History rows and details, Clear sheet, notes editor; plant, clear and sheet motion with a reduced-motion fade | `ui/planting`, `ui/history`, `ui/notes`, `ui/components` | Designer |

**Around the notes-autosave patch.** That patch lands on `main` and touches the notes editor and the Notes card. PRs 1 to 4 don't touch `ui/notes`. Before PR 5 starts, the builder waits for the patch to merge, merges `main` into the feature branch and checks the build. If the patch slips, PR 5 starts with History and the Clear sheet and does the notes editor last.

**Tests.**

- JVM: `CropArt.forName` for exact, plural, last word, alias, mixed case and spacing, unknown names and an emoji first letter. Every drawing parses and stays inside the 48 grid, which catches porting typos.
- Compose previews: all 16 icons and the seal, planted and planned, at 24, 32, 44 and 72 dp; every screen at font scale 2 to check that labels don't wrap.
- Compose UI: the existing square content descriptions and sheet flows still pass unchanged.
- Empty states: the empty yard, an empty bed, a bed of only planned crops and an empty History list each get a preview and a phone screenshot.
- On the phone: the verify-on-phone screenshots go to the designer for sign-off, plus pinch-zoom on a 20-bed yard for PR 3.

## Decisions and open items

No product questions are open. These engineering calls go into `docs/decisions/` in PR 1.

| Decision | Chosen | Rejected, and why |
| --- | --- | --- |
| Font delivery | Five static Gabarito TTFs bundled in `res/font` | Downloadable Google Fonts: needs Play services, loads late and breaks previews. One variable font: smaller, but weight handling is less predictable in previews and Robolectric. |
| Icon format | Path layers drawn by our own `drawCrop` | Vector drawables: no dashed strokes for planned crops, can't drop detail layers at small sizes, and don't draw on the yard canvas. |
| Crop matching | Exact, plural, last word, then a short alias list | Exact match only: "Cherry tomato" and "Peas" would get letter seals. |
| App identity | Keep `com.gardeningapp` | A new `applicationId` installs as a second app and leaves the garden behind. |

**Before PR 4.** The designer gives the edit-mode map and header colors and the notice banner colors in Heirloom. The system doesn't cover them yet.
