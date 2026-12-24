# PRD: Harvest basket

Status: Approved · Owner: Justin · Last updated: 2026-12-24 · [Doc](https://claude.ai/artifact/2sPtwoxfV4dCEQBQ2W7zN1)

When a gardener logs a harvest, a handful of the crop jumps into a basket that gets fuller each time. When the basket is full, it tips over and the vegetables spill off the screen. For the next 1 to 20 harvests, usually 5 to 15, the crop pops straight out of its bed instead, and then a new basket starts.

Design: [Harvest celebration ideas](https://claude.ai/artifact/SCEqHgrKfJ6qT7MDHvgpoZ#page-r2), round 2, the fourth phone (idea 8). It’s playable.

Build plan: [tech spec](https://claude.ai/artifact/KZw7YnSygTjmtyXvgigLvh).

## Problem

Logging a harvest is the best moment in the app’s year, and today it ends with a small message, “Harvest logged.” A user who loved the vegetables filling the screen in the trailer asked for a celebration there.

We showed her seven versions over two rounds. Filling the whole screen was “a lot,” and one tomato dropping into a basket felt small. She liked the basket getting fuller, and she adored it tipping over. She also liked a version with no basket, where a handful of the crop pops out of the bed. This design uses both. That is one person’s reaction to a prototype, so we should watch how it wears over a real season.

## Goals

1. Logging a harvest feels good the first time and still feels good on the hundredth.
2. It never slows her down. She can log three plantings in a row without waiting for an animation.

## What it does

1. **Every new harvest gets an animation.** While a basket is filling, it rises above the message, holding what she picked earlier. A handful of the new crop jumps from its planting into the basket, and the basket drops away. This takes about 2 seconds.
2. **The basket shows her real harvests.** The crops in it are the ones she logged since this basket started, in the order she logged them. It carries over from one year to the next, so someone who harvests only a few times a year still gets to ten.
3. **A full basket tips over.** Ten harvests fill it. On the tenth, the basket flips, everything spills off the screen, and it comes down empty. This takes about 3.5 seconds.
4. **Then the crop pops out of its bed.** After a full basket, the next 1 to 20 harvests pop: a handful of the crop jumps up from its planting and falls off the screen, with no basket. The number is random and different on each phone. About three times in four it is between 5 and 15, and it averages 10 or 11. Then a new basket starts. Harvests that pop don’t go into a basket.
5. **It stays out of the way.** The harvest is saved before anything moves. The message and Undo stay on top, and a tap on the garden ends the animation early.
6. **It plays wherever she logs from,** including a planting’s details and a harvest that also clears the planting.
7. **Fixing a mistake is quiet.** Editing, deleting or undoing a harvest never plays it. The basket just matches what’s logged the next time it appears.
8. **Harvests she already logged count,** so a gardener who updates mid-season starts with a partly full basket.
9. **Phones with animations turned off** show only the message. Screen readers hear only “Harvest logged.”

There’s no sound, and the only new text is in Settings.

## More crop drawings

The basket only works if her crops look like crops. The app has 16 drawings today, and they cover 21 of the 73 common crops it recognizes on seed packets. The rest show a letter.

We’ll bring that to 439 before the basket ships ([New crops page](https://claude.ai/artifact/SCEqHgrKfJ6qT7MDHvgpoZ#page-crops)). All 73 get one, and so do less common crops such as ginger, hops and fruit trees. The variety picks the picture, so a Sungold looks like a Sungold and a jalapeño doesn’t look like a habanero. The drawings appear everywhere a crop does: the map, Seeds, To do, History and the basket.

## Turning it off

Some people may find it tiresome, so Settings gets a new section, **Animations**, between Reminders and About Heirloom. It holds one switch, on by default, and has room for others later.

- Switch: **Harvest basket**
- Line under it: “A short animation after you log a harvest.”

With the switch off, logging a harvest shows only the message. Those harvests still count, so the basket is up to date if she turns it back on.

## Not in this release

- A basket that stays on the garden screen all year, or a page showing what’s in it.
- A count of baskets filled. It could start to feel like a score.
- Celebrations for planting, clearing or finishing a season.

## Risks

- **It gets old.** The prototype only lets us simulate repetition. We should ask her again after a few weeks of real use. Anyone who tires of it can turn it off.
- **The basket seems to go missing.** She may wonder where it went during the pops. We should ask her about this too.
- **Crops without a drawing.** Something we haven’t drawn still shows as its letter seal in the basket, which is plainer.
- **Slower phones.** The tip-over moves about 25 drawings at once and has only been tried in a browser. The build should check it on a real phone early.
