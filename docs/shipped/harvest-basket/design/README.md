# Harvest celebration ideas

Source of the canvas https://claude.ai/artifact/SCEqHgrKfJ6qT7MDHvgpoZ. Built on the harvest logging prototype (../harvest-logging).

- `fx.js`: the celebrations (round 1: fill, hop, season, card; round 2: basket, pop, home). Change timing and layout here. SEQ is the pretend season behind the "Next harvest" button.
- `engine.js`, `template.html`, `defs.html`, `strings.json`: the prototype, with the celebration layer and the buttons under the phone.
- `python3 notes.py`, then `python3 build.py <out>/project` builds the boards and canvas.json. Add `test` for 2x font boards.
- To run locally, save the canvas type's `artifact-type/dc-runtime.js` as `<out>/project/support.js`; don't publish it. `shot.js` steps through frames and `flow.js` clicks through every board (paths inside are relative to the source folder).

## Approved design: idea 8 (Justin, 2026-12-24)

The board is `Cycle` (fourth phone on Round 2). The PRD holds the behavior: https://claude.ai/artifact/2sPtwoxfV4dCEQBQ2W7zN1. Details it leaves out:

- **Which one plays**: walk her harvests in the order she logged them: ten go in the basket, then 1 to 20 pops, usually 5 to 15, then a new basket. The number of pops is `1 + nextInt(10) + nextInt(11)`, like adding two dice, drawn once per basket, and each phone gets its own luck (Justin, 2026-12-24). The Cycle board does the same: `phase(n)` and `pops()` in `engine.js`.
- **Rolls must be stable.** The prototype keeps random rolls in memory. The app should get the same answer each time it works out the round, and undoing a harvest then logging it again shouldn't change the result. Working from a saved seed and the harvest's place in the count does this; seeding by its row id doesn't, because logging again makes a new row.
- **Order by when she logged it**, not the harvest's date, so a back-dated harvest doesn't reshuffle the basket.
- **Basket**: `FX.basket` in `fx.js`. 2.1 s, or 3.4 s when it tips over. It sits behind the message. Six drawings jump each time; `shown(k)` says how many stay in the pile (24 when full).
- **Pop**: `FX.pop`. Ends once the last crop has passed the bottom of the screen (about 2 s at most), 11 drawings, each 64 to 90 dp, starting 0.03 s apart from the planting's place on screen and landing across the full width. It falls behind the message.
- If the planting isn't visible on the map (she logged from its details), the crop starts from 195, 560 on the 390 by 844 board, which is the middle of the screen near the message.
- Message and Undo stay on top. A tap on the garden ends the animation.
- Not tried on a real phone. The tip-over is the heaviest moment.
- `docs/design-system.md` says "Nothing loops or bounces". It needs an exception for this when the docs land.
