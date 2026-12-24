# Crop drawings tech spec

Status: Approved · Owner: Justin · Last updated: 2026-12-24 · [Doc](https://claude.ai/artifact/N5UtG9mFnfUd8Voq9W51pd)

The app goes from 16 crop drawings to 439, and a planting’s variety now helps pick its picture. It ships as one PR to `main`, before the harvest basket, with no database change and no new words in the app.

The drawings are the approved set on the [New crops page](https://claude.ai/artifact/SCEqHgrKfJ6qT7MDHvgpoZ). The basket is not part of this work.

## What the gardener sees

- **Variety picks the picture.** Pepper with the variety Jalapeño shows a jalapeño, on the map and in every row about a planting or a packet.
- **A row about a whole crop shows the plain crop.** Those are the crop headings in Seeds and the crop sheet.
- **Existing gardens update by themselves.** The picture is worked out from the names already saved, so nothing is migrated and renaming a crop still changes its picture.
- **The plain pepper turns from gold to green.** Red, orange, yellow and other peppers have their own drawings now. The other 15 current drawings stay the same.
- **Small spelling mistakes still find the crop.** Anything unrecognized keeps its letter seal.
- **Planned crops stay dashed outlines,** drawn so that overlapping petals no longer tangle.

## Matching a name to a drawing

The rules are the designer’s, with a stricter spelling guess.

1. The crop’s own words pick a family. The longest known name at the end wins, so “Sweet pea” is not a pea.
2. Within the family, the longest known name in the variety picks the drawing.
3. Failing that, a color word in the variety picks that color. Failing that, the plain crop.
4. If the crop name is unknown, the closest known spelling is used, but only if one family is clearly closest.

**The spelling guess allows one slip in names under 8 letters and two from 8 letters up.** Swapped neighbors count as one slip. The designer’s version allowed one wrong letter in three, which gave pictures to words that aren’t crops. I ran both on the same lists:

| Test | One in three | This spec |
| --- | --- | --- |
| Non-crop words wrongly given a picture by the spelling guess (Sprinkler, Gravel, Chicken) | 10 | 0 |
| Misspelled crops left with a letter, of 122 | 9 | 10 |

The lists are mine, so they show the direction and not a real-world error rate. “Allysum” is common enough that it is added as a known spelling.

## Planned crops

Today’s code strokes every shape as a dashed outline and hides nothing, so flowers with many petals turn into dark tangles. The new code fills each piece of a filled shape with the soil color before stroking it (open lines are only stroked, so they hide nothing), so front pieces cover the lines behind them, and caps line width at 2. It still looks unfilled. I compared both in a browser on 18 crops at four icon sizes. The tangles clear up. Lantana and alyssum are still the densest at 18 to 24 dp, so they go on the phone check.

## Engineering decisions

| Decision | Why | Rejected |
| --- | --- | --- |
| The drawings are one JSON file in `assets`, one drawing per line, read with Android’s `JsonReader` | 320 KB, about 68 KB compressed. No new library, and a changed drawing is a one-line diff | Kotlin source like today’s: thousands of lines that nobody reads |
| The file is the only source for drawings, names and washes | One place to add a crop. The per-crop washes in `CropPalette` go away | Keeping the first 16 in Kotlin |
| `CropDrawings.get(context)` loads once and keeps the result. `MainActivity` starts it on a background thread behind the splash | The first frame never parses the file unless it gets there first, and then it waits instead of showing letters. Previews and tests load on demand | Loading in `GardenApplication`, which also runs for every reminder notification |
| `variety` is a required parameter of `CropIcon` | The compiler finds every caller | A default of null, which would hide a missed screen |
| Matches are cached by crop and variety | An unknown name is compared with every known name | Storing the drawing in the database, which would go stale with each new set |

## Traps

- **Color patches.** 27 layers have a line width of 0.01, meaning fill only. Skip the stroke when the width is under 0.1, since Android draws hairlines for near-zero widths. Leave these layers out of planned crops.
- **Splitting pieces.** Split a shape’s path at each `M`. Don’t add a closing `z`: seven corn and Brussels sprouts drawings have open pieces.
- **Speed.** A lantana has 55 layers and a tomato has 2, and `drawPlants` draws every plant in a planting, even off screen. Skip plants outside the visible area. Then test the map with 100 lantanas in one bed, both planted and planned. If the 90th percentile frame while panning is over 16 ms, cache each icon as a bitmap in the same PR.
- **Tests and previews that use okra as the letter-seal example.** Okra has a drawing now. Use Hosta.
- **Doc size limits.** `design.md`, `design-system.md` and `code-style.md` are close to the 10 KB limit. The wash table in `design-system.md` goes, which makes room there.

## Build

One PR of about 700 changed lines plus the data file. It branches from `main` as `claude/crop-drawings`. The finished files are in the project folder `specs/crop-drawings/`: the JSON, the match cases, the rules in `match.js`, and a README saying where each goes.

| File | Change |
| --- | --- |
| `assets/crop-drawings.json` | New. Copy as is |
| `ui/components/CropDrawings.kt` | Replace the 16 Kotlin drawings with the loaded set, its cache and `find(cropName, variety)` |
| `ui/components/CropDrawingsReader.kt` | New. JSON to `CropArt`: S is a filled body shape with an Ink line, L a body line, D a detail, H a highlight |
| `ui/components/CropMatcher.kt` | New. Port of `match.js`, with no Android code |
| `ui/components/CropArt.kt`, `CropLayer.kt`, `DrawCrop.kt` | Drop `forName` and the aliases, add family and names, planned pieces, the soil color and the no-stroke rule |
| `ui/components/CropIcon.kt`, `PlantingArt.kt` | Take the variety. Skip plants off screen |
| `ui/yard/YardBed.kt`, `LiftedPlanting.kt` | Pass the drawings to `PlantingLook`, and remember the lifted planting’s look |
| `ui/components/CalendarMark.kt`, `MonthCalendar.kt`, `ui/todo/TodoViewModel.kt`, `ui/planting/ClearSquareSheet.kt` | Carry the variety, which they don’t have today |
| `HistoryItemRow`, `HistoryDetailsScreen`, `PlantingDetailsSheet`, `AmountLeftSheet`, `PacketSheet`, `MatchingPacketsSheet`, `NextReminderBar`, `TodoLineRow`, `DepartingCrop` | Pass the variety they already have |
| `SeedsList`, `CropSheet` | Pass null for the plain crop |
| `ui/theme/CropPalette.kt` | Keep only the colors still used |
| `MainActivity.kt` | Start loading in the background |
| Docs | `design-system.md` crop icons section, `decisions/theme.md` and `decisions/design.md` entries, a “Crop family” glossary term, this spec in `docs/shipped/crop-drawings/`, and a release notes draft written by the copywriter |

## Tests

- **Matching:** all 214 crop and variety pairs in `crop-matches.tsv` get the listed drawing or a letter. They cover the app’s 73 common crops, the scanned packets, misspellings, words that aren’t crops, non-Latin names, an emoji and an empty name.
- **The data:** 439 drawings, unique names, one plain drawing or more per family, every variety name finds its own drawing, every path parses and stays inside the 48 grid.
- **Drawing:** planned and planted icons draw at every size, a planned shape hides the line behind it, and a color patch has no outline.
- **Screens:** the calendar and the Clear sheet get the variety. A crop heading in Seeds gets the plain crop.
- **Empty states:** an empty garden, an empty bed and a planting with no variety.
- **On the phone, once:** her pollinator flowers (nasturtium, alyssum, lantana) and zinnia and dahlia, planned and planted, from zoomed out to one foot across. Also the map speed test, startup time, and Seeds, To do and History at default and 2x font. The designer signs off from the same session.

Merging to `main` needs Justin’s OK after the phone check.
