# Harvest basket tech spec

Status: Approved · Owner: Justin · Last updated: 2026-12-24 · [Doc](https://claude.ai/artifact/KZw7YnSygTjmtyXvgigLvh)

The harvest animation ships as one PR to `main`, after the crop drawings. It needs no database change, because the app can work out what to play from the harvests she has already logged and one random number saved on her phone.

It follows the [PRD](https://claude.ai/artifact/2sPtwoxfV4dCEQBQ2W7zN1) and the [approved design](https://claude.ai/artifact/SCEqHgrKfJ6qT7MDHvgpoZ#page-r2) (round 2, idea 8). There are no open product questions.

## Behavior the prototype doesn’t show

Approving this spec approves these too.

- **A tap that ends the animation still does its job.** Tapping another planting ends the animation and selects that planting, so she can log the next one without an extra tap.
- **From a planting’s details,** the animation plays over the details, and the crop starts from the lower middle of the sheet. In the prototype it would be hidden behind them.
- **From To do,** harvests are logged in the details, so it plays there too. If she also clears the planting, the details close and it plays over the To do list.
- **Harvest and clear on the map** plays along with today’s animation of the crop drifting to History. The designer checks the pair on the phone.
- **Undo ends it at once,** and so does switching tabs. It never starts again when she comes back.
- **Deleting an old harvest takes one crop out of the basket.** The basket holds the latest harvests, so the oldest crop in it drops out, whichever harvest she deleted.
- **Every phone gets its own run of luck.** A full basket is followed by 1 to 20 pops, usually 5 to 15. One phone might get 10, 17 and 6 pops, and another 18, 14 and 8. Undo and logging again gives the same result.
- **Some gardeners will see a pop before they ever see a basket.** Harvests logged before the update count, so someone with 10 already has a full basket behind them and gets 1 to 20 pops first.

## Which animation plays

The answer depends on how many harvests she has logged and on her phone’s seed, a random number. The app picks the seed once, the first time it needs it, and keeps it with her other preferences. It is backed up and restored with them. Nothing else about the basket is stored.

1. After a harvest is saved, count all her harvests. That count is the new harvest’s place.
2. Walk from place 1 to that place. Ten go into a basket. The next 1 to 20 harvests pop. The one after that is number 1 of a new basket.
3. The number of pops is 1 + nextInt(10) + nextInt(11), in that order. Like the sum of two dice, middle numbers come up most. The draws come from `java.util.Random` with her seed, drawn once per basket, in order.
4. For a basket harvest that is number *k*, load the crop and variety of the last *k* harvests by row id. That is the order she logged them, whatever dates she gave them. A renamed crop shows its current name.

Undo lowers the count by one, so logging again lands on the same place and plays the same thing. In 100,000 simulated baskets the average was 10.5 pops, and 78% had 5 to 15. A single pop and 20 pops each came up about 1 time in 100. A full round is 11 to 30 harvests, 20 or 21 on average.

## Playing it

**Timing and layout** are a direct port of `FX.basket` and `FX.pop` in the prototype’s `fx.js`. They become plain functions from seconds to positions, with no Android code, so they can be tested against positions exported from the prototype.

**Where it draws.** One layer, `HarvestAnimationLayer`, goes wherever “Harvest logged.” is showing:

| Surface | Layer sits | Crops start from |
| --- | --- | --- |
| Garden map | Above the map, below the tray, reminder bar and message | The planting’s center on screen, or halfway across and two thirds down if it’s out of view |
| Planting details (Garden and To do) | Above the sheet’s content, below the message | Halfway across, two thirds down |
| To do list | Above the list, below the message | Halfway across, two thirds down |

- The basket rests on the top edge of the message. That edge is read on every frame, because the tray grows when a first harvest adds “Harvesting since”.
- The design is 390 dp wide. Pop landing spots stretch to the real width. The basket needs 260 dp above the message, and with less, such as in landscape, the whole scene shrinks to fit.
- The layer takes no touches and has no screen reader text.

**Speed.** The tenth harvest moves 30 drawings at once, and one lantana has 55 layers. So each crop is drawn once into a bitmap, with its pale outline, before the clock starts. Each frame then only moves bitmaps. The bitmaps are dropped when the animation ends.

## Settings and app text

The switch is saved with her other preferences, so it is backed up and restored with them. A tap anywhere on the row flips it. With it off, or with the phone’s animations off, no layer is drawn. Harvests still count either way, because the count comes from the log.

The copywriter has checked these. There are no other new words in the app.

| Key | Text |
| --- | --- |
| `settings_animations` | Animations |
| `settings_harvest_basket` | Harvest basket |
| `settings_harvest_basket_line` | A short animation after you log a harvest. |

## Engineering decisions

| Decision | Why | Rejected |
| --- | --- | --- |
| Work out the basket from the harvest count and one saved seed | It can’t disagree with the log after an undo, a delete or a restored backup | A basket column on each harvest, which needs a migration. A saved basket start, which is a second copy to keep right |
| Draw the number of pops once per basket, in basket order | Undo and logging again gives the same result, as the design asks | A roll per harvest, which needs a table of chances. Tying luck to the row id, since logging again makes a new row |
| `java.util.Random`, one stream from the seed | Java promises the same numbers on every version | Kotlin’s `Random`, whose numbers may change in a later version. A new generator per basket, since neighboring seeds give similar first numbers |
| Move bitmaps, not paths | The cost per frame no longer depends on how detailed a crop is | Drawing paths each frame, over 1,300 layers for a basket of lantana |
| One layer inside each surface | A sheet opens in its own window, which hides anything drawn behind it | A full-screen popup, which would take every touch or none |
| Port the motion to Kotlin | Small, testable, and uses her real crops | A Lottie or video file, which can’t show the crops she picked and adds a library |

## Traps

- **The harvest is already saved when this runs.** Load the animation outside `HarvestEditor.attempt`, after the message is set. If loading fails, including with an `IOException`, show only the message. Never “couldn’t save”.
- **`YardViewModel` has room for one more flow** in `records`, which combines four of a possible five. `SettingsViewModel.data` is the same.
- **Tap to end** watches the first touch in the initial pass and doesn’t consume it. Consuming it would break map taps.
- **Capture the bed and area before saving.** After “Save and clear” the planting is gone from the map’s state.
- **Clear the animation when its layer leaves the screen,** as `MessageHost` does with its message. Otherwise it plays again on the way back.
- **Start the clock on the first frame after the bitmaps are ready,** or a slow phone skips the beginning.
- **The prototype’s random layout** uses its own small generator (`rnd`). Port it with `Long` arithmetic or the pile won’t match.
- **Names.** `HarvestBasket` is already the small basket mark on the map, and “Round” already means a repeat of a reminder. Use the names below.

## Build

One PR of about 1,000 changed lines plus tests, on `claude/harvest-basket`. It branches from `main` once the crop drawings are merged, since it uses `CropDrawings.find(cropName, variety)`. The test files are in the project folder `specs/harvest-basket/`.

Build the bitmaps and the tip-over first and try them on the phone before the rest. That is the one part that could change the plan.

| File | Change |
| --- | --- |
| `data/HarvestPlay.kt` | New. `Basket(number)` or `Pop(number)`, and the walk from a place to one of them. No Android code |
| `data/HarvestCelebration.kt` | New. The play, plus the crop and variety of each harvest in the basket, oldest first |
| `data/HarvestRepository.kt`, `dao/HarvestDao.kt` | Add `latestCelebration(seed)`: the count and the latest harvests with their crops, read in one transaction |
| `data/AnimationSettings.kt` | New. The Harvest basket switch, on by default, and the seed, in the existing preferences. Create the seed inside one preferences edit, so two callers can’t get different ones |
| `GardenApplication.kt` | Provide `AnimationSettings` |
| `ui/harvests/HarvestAnimation.kt` | New. What the layer needs: an id, the celebration, the crop, the bed and the area |
| `ui/harvests/BasketMotion.kt`, `PopMotion.kt` | New. Ports of `FX.basket` and `FX.pop` |
| `ui/harvests/CropSprites.kt` | New. Crops, or their letter seals, as bitmaps with a pale outline |
| `ui/harvests/HarvestAnimationLayer.kt` | New. The clock, the drawing, the end-on-touch modifier, and previews of basket 1, 6 and 10 and a pop |
| `ui/components/HarvestBasket.kt` | Share the basket’s shapes, so the animation can draw the handle behind the crops and the front over them |
| `ui/harvests/HarvestEditor.kt` | Load the animation after a new harvest is saved, never after an edit or delete |
| `ui/yard/YardViewModel.kt`, `YardUiState.kt`, `YardRoute.kt`, `YardScreen.kt` | Hold the animation, place the layer, end it on Undo |
| `ui/todo/TodoViewModel.kt`, `TodoUiState.kt`, `TodoRoute.kt`, `TodoScreen.kt` | The same |
| `ui/planting/PlantingSheets.kt`, `PlantingDetailsSheet.kt` | A slot for the layer between the content and the message |
| `ui/settings/` screen, state, callbacks, route, view model and rows | The Animations section and its switch |
| Docs | An exception to “Nothing loops or bounces” in `design-system.md`, entries in `decisions/harvests.md`, glossary terms “Harvest animation”, “Place” and “Pop”, the PRD, spec and design source in `docs/shipped/harvest-basket/`, README, and a release notes draft. README and release notes go through the copywriter |

## Tests

- **Which one plays:** all 200 places for both seeds in `harvest-places.tsv`. With seed 6, log, undo and log again gives the same result at places 10, 11, 20 and 21. The seed is created once and then stays the same.
- **What’s in the basket:** back-dated harvests, a cleared planting, a removed bed, a renamed crop, no variety, a deleted harvest and a restored one.
- **Motion:** every position in `animation-frames.tsv`, exported from the prototype, within 0.5 dp. Also a short layer and a wide one.
- **When it plays:** after a log and a log-and-clear. Never after an edit, a delete or an undo, with the switch off, or with the phone’s animations off. A failed load still shows “Harvest logged.”
- **Ending:** a tap on another planting ends it and selects that planting. Undo works while it plays. Switching tabs and back doesn’t replay it.
- **Empty states:** the first harvest ever, a crop with no drawing, and Settings before preferences load.

**On the phone, once,** in the dev app with sample harvests:

- A basket at 1, 6 and 10, and a pop, from the map, from details and from To do, at default and 2x font.
- Harvest and clear, a planting near each edge of the screen, and landscape.
- The tip-over with ten lantana harvests. The 90th percentile frame should be under 16 ms.
- Three plantings logged in a row without waiting.

The designer signs off from the same session. Merging to `main` needs Justin’s OK after that.
