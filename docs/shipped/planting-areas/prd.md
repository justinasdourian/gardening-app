# PRD: Planting areas

Status: Approved 2026-12-18, revised 2026-12-21 · Owner: Justin · [Review doc](https://claude.ai/artifact/FQcRC3Meewm4qtN9YyXzv9) · [Tech spec](tech-spec.md) · [Design](design/)

## Problem

The app makes Tess record her garden one square foot at a time, and real beds aren't planted that way. Every planting today fills exactly one 1x1 spot. A row of carrots across a 4-foot bed is four separate plantings, entered four times, and shows up as four rows in History. A zucchini that sprawls over 3x3 feet is either one spot, which misstates the bed, or nine, which is nonsense.

Gardeners plant in two ways. They sow some crops thickly over an area, such as carrots, arugula and radishes. They space others out and give each plant room, such as tomatoes, zucchini and pumpkins. Neither fits a one-foot grid. The square model was a simple “v1” approach that needs to be fixed now that we’ve moved beyond the basic framework that we used to start the app.

This release replaces the one-spot-per-planting model with planting areas: Tess marks the part of a bed she planted, says what's in it, and says how it was sown.

## Goals

1. Tess records a planting once per crop patch, the way she planted it, not once per square foot.
2. A bed on the map looks like her real bed: big patches look big, spaced plants look spaced.
3. Nothing she has already recorded is lost: current plantings, History, notes, seed packet links and ready dates carry over.

Anything not described here is out of scope. Future ideas live in the [backlog](https://claude.ai/artifact/Fi4Ht7ugv2okryRDHJWagd).

## Who it's for

Tess has 5 beds, about 100 square feet, in zone 7, with a spring and a fall planting window. She plants in short bursts, often outside with one free thumb. On a planting day she might sow two patches of carrots and radishes, set in two tomatoes and a zucchini, and want it all recorded before she goes inside. Today that bed alone can take dozens of taps. The bar for this release is that recording a bed takes about as many steps as the number of crops she planted in it.

## What it does

**Planting areas replace spots.** A planting covers an area of a bed instead of one square foot. Tess taps open ground in a bed, which places a one-foot planting she can resize, then fills in the same planting form she uses today: crop, variety, planted date, seed packet and notes. The bed shows no grid. Areas snap to an invisible grid of small fractions of an inch, so Tess can make the bed look roughly like the real one without lining anything up. Beds keep their size in whole feet and their place on the yard map.

**How it was sown.** Each planting is either sown or planted, because that is what makes a carrot patch different from two tomato plants. A sown planting covers a patch thickly, such as carrots, arugula or radishes, and has no plant count. A planted one holds a set number of plants, such as two tomatoes, and keeps the plant count the form has today. The bed shows the difference, so a thick patch looks different from a few spaced plants. How to show a large area that holds one plant, such as a pumpkin, is for design.

**One planting, one record.** An area is one planting everywhere in the app. It has one planted date, one seed packet link, one ready date (planted date plus the packet's days to maturity, as today) and one set of notes. It appears as one row in History. Planned plantings, Cancel plan and Clear work on an area the same way they work on a spot today.

**Tapping the bed.** Tapping a planted area opens its tray, as tapping a spot does today. Tapping open ground places a new one-foot planting with handles to size it, and Next opens the form. Holding a bed’s name edits the bed, including moving it. All of this lives alongside panning the map and moving the bed. Every planting gets a tap target of at least 48 dp, and the nearest one wins.

**Changing an area.** Tess can change an area after planting it, because gardens change mid-season: a patch gets thinned, half the radishes come out, a squash spreads. She drags an edge to make an area smaller or bigger. It stays one planting with its original planted date, and History shows it once, when it is finally cleared. She can also move a planting anywhere open, including into another bed, and planned plantings move the same way. A moved planting keeps its planted date, notes and seed packet, and History shows the bed it is in when it is cleared.

**Design.** Approved by Justin on 2026-12-18 and revised after the phone check on 2026-12-21: [Planting areas design](https://claude.ai/artifact/U47AWkmAxq2MLTkK1iSaHN). Everything happens on the garden map, which zooms in until one foot fills the screen. She taps open ground to place a planting and drags its edges to size it, holds a planting to move it anywhere, including into another bed, and taps a bed’s name to zoom to it. Labels always run across: crop first, variety after it or below it, cut short with “…” when it doesn’t fit. Each planting links to at most one seed packet.

## Existing plantings and History

Every planting already recorded becomes a one-foot area in the same place. Its notes, dates, bed name, seed packet link and ready date don't change, and History keeps one row for it as today. Nothing merges: three neighboring tomato spots become three small areas, and Tess can clear and redraw them as one if she wants. A packet that a planting was planted from still can't be deleted.

The backlog item "Plantings bigger than one square" is folded into this release. Interplanting, including areas that overlap, stays in the backlog as an important next step.

## Success

Success is checked on Justin's phone at the end-of-feature phone check, with no wait for a season:

1. Recording a test bed planted the way Tess would plant it (two sown patches and three spaced plants) takes one planting entry per crop.
2. Each bed on the map, at a glance, matches a sketch of the real bed: Justin can tell which patches are sown thickly and which hold a few plants.
3. After updating from the current release, every planting, note, packet link and ready date Justin had before is still there and correct.

Through the spring season, the household records every new planting with areas and never falls back to spots or a notes app.

## Describing a planting in words

Not in this release (Justin, 2026-12-18). Typing or saying something like "two rows of Nantes carrots, sown thick, left side" and having Gemini Nano fill in the planting moves to the backlog as the next step on top of planting areas. This release’s data model and planting form are built so that feature can fill in a planting without data changes; the [tech spec](https://claude.ai/artifact/BKPteMohUC3ZTV3hKNxq1B) says how.
