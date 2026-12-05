# PRD: Garden bed v1

Status: Draft · Owner: Justin · Last updated: 2026-12-05

## Problem

A home gardener loses track of what's planted where and when. That gap makes it hard to answer the next questions: when can I harvest, what seeds do I still have, and what should go in this spot next season. V1 solves only the first part: a reliable record of what's in the bed right now.

## Users

Justin's household. Everyone uses Android. No accounts, no public release.

## Goals

1. See the whole 4x8 bed at a glance and know what's in each square.
2. Record a planting in under 10 seconds from opening the app.
3. Keep planting history intact so later features (harvest dates, rotation) can use it without a data migration.

## Non-goals for v1

- Expected harvest dates and reminders
- Seed inventory
- More than one bed, or beds of other sizes
- Yield tracking and rotation suggestions
- Sync between phones, accounts, or a backend
- iOS

## What v1 does

**Bed grid.** The home screen shows one 4x8 bed as 32 one-foot squares. Each planted square shows the crop name. Empty squares look clearly empty.

**Plant a square.** Tap an empty square, pick or type a crop, and set the planting date (defaults to today). One crop type per square.

**View and edit a square.** Tap a planted square to see the crop and planting date. From there you can fix a mistake (edit crop or date) or clear the square when the crop comes out.

**Persistence.** Data stays on the device in a local database and survives app restarts and updates.

## Data model

The model is built for the roadmap, even though v1 uses only part of it. Facts:

- **Bed:** id, name, width and length in squares. V1 creates one 4x8 bed automatically.
- **Crop:** id, name. A small catalog that grows as the user types new crops. Later fields (days to harvest, family for rotation) attach here.
- **Planting:** id, bed, row, column, crop, planted date, removed date (empty while in the ground).

Clearing a square sets the removed date instead of deleting the row. That's the key choice: the planting table doubles as history, which is what yield and rotation features will need.

## Success criteria

- Justin's household uses it for the current bed through one full planting cycle instead of notes or memory.
- Every square in the real bed matches the app.

## Assumptions

These are my guesses, not decisions. Flag any that are wrong.

- Crops are free text with autocomplete from previously used names, not a preloaded list.
- The grid displays 4 columns by 8 rows (portrait), since that fits a phone screen best.
- A square with a planted date in the future counts as "planned." No separate planned state in v1.

## Open questions

1. **Shared or per-phone?** V1 stores data on one device. If two people in the household want to update the same bed, we need sync, which is a big scope jump. Is one phone enough for v1?
2. **Backup.** If the phone is lost, the data is gone. Is that acceptable for v1, or do we need export or Android's built-in backup?
3. **Variety.** Do you need to track variety (e.g. "Cherokee Purple" vs. just "tomato") in v1, or is crop name enough?
4. **Planting count.** Square-foot gardening often puts several plants in one square (e.g. 9 carrots). Track the count, or skip it?
