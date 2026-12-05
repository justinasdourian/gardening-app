# PRD: Garden bed v1

Status: Approved · Owner: Justin · Last updated: 2026-12-05

## Problem

A home gardener loses track of what's planted where and when. That gap makes it hard to answer the next questions: when can I harvest, what seeds do I still have, and what should go in this spot next season. V1 solves only the first part: a reliable record of what's in the bed right now.

## Users

Justin's household. Everyone uses Android. No accounts, no public release. One phone holds the garden; no sharing between phones.

## Goals

1. See the whole 4x8 bed at a glance and know what's in each square.
2. Record a planting in under 10 seconds from opening the app.
3. Keep planting history intact so later features (harvest dates, rotation) can use it without a data migration.

## Non-goals for v1

Anything not described in this PRD. Future ideas live in the [Gardening app backlog](https://claude.ai/artifact/Fi4Ht7ugv2okryRDHJWagd).

## What v1 does

**Bed grid.** The home screen shows one 4x8 bed as 32 one-foot squares. Each planted square shows the first letter of its crop name. Empty squares look clearly empty.

**Design.** The approved screen design, including the plant, view, edit and clear flows, is the [bed grid screen mockup](https://claude.ai/artifact/4NLRTsJ5EweDXj412C7iDM).

**Plant a square.** Tap an empty square, pick or type a crop, optionally add a variety and plant count (defaults to 1), and set the planting date (defaults to today). One crop type per square.

**View and edit a square.** Tap a planted square to see the crop and planting date. From there you can fix a mistake (edit crop or date) or clear the square when the crop comes out. Clearing asks for the removal date (defaults to today), since it's often logged late.

**Persistence.** Data stays on the device in a local database and survives app restarts and updates. Android Auto Backup copies it to your Google account, so a new phone restores the garden.

## Data model

The model is built for the roadmap, even though v1 uses only part of it. Facts:

- **Bed:** id, name, width and length in squares. V1 creates one 4x8 bed automatically.
- **Crop:** id, name. A small catalog that grows as the user types new crops. Later fields (days to harvest, family for rotation) attach here.
- **Planting:** id, bed, row, column, crop, variety (optional text), plant count (default 1), planted date, removed date (empty while in the ground). Row and column identify the square internally, so squares need no table of their own.

Clearing a square sets the removed date instead of deleting the row. That's the key choice: the planting table doubles as history, which is what yield and rotation features will need.

## Technical notes

- **Migrations from day one.** Auto Backup can restore an older database into a newer app version, so every schema change ships with a Room migration and exported schema. No destructive fallback, ever.
- **One active planting per square.** A unique index on bed, row and column where removed date is empty enforces it in the database, not just the UI.
- **Dates are calendar dates.** Planted and removed dates are stored as local dates, not timestamps, so time zones and daylight saving can't shift them.
- **Crop names are normalized.** Names are trimmed and matched case-insensitively, so "Tomato" and "tomato " are one crop.
- **Backup is best effort.** Auto Backup runs roughly daily and only if the phone's Google backup is on. We test one restore before relying on it.

## Success criteria

- Justin's household uses it for the current bed through one full planting cycle instead of notes or memory.
- Every square in the real bed matches the app.

## Assumptions

These are my guesses, not decisions. Flag any that are wrong.

- Crop and variety are free text ("tomato" and "Cherokee Purple"), each with autocomplete from names used before. Variety is optional. No preloaded list. (Confirmed.)
- The grid displays 4 columns by 8 rows (portrait), since that fits a phone screen best. (Confirmed)
- A square with a planted date in the future counts as "planned." No separate planned state in v1.  (Confirmed)
