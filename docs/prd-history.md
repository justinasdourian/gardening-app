# PRD: Planting history

Status: Approved · Owner: Justin · Last updated: 2026-12-06

## Problem

The app keeps every planting after its square is cleared, but nothing shows it. A gardener who wants to know how last spring's Cherokee Purple did has to rely on memory. This release adds a History tab that answers one question: how did this planting do? It's about the plant, not the bed.

## Goals and success

1. Find any past planting and see how it did in a few taps.
2. Capture how a planting is doing, in the gardener's own words, while it's fresh.

Success: through one full season, Justin's household writes notes on most crops it clears and uses History, not memory or a notes app, to answer "how did that crop do?"

Anything not described here is out of scope. Future ideas live in the [backlog](backlog.md).

## What it does

**Tabs.** The app gets a bottom tab bar with two tabs: Garden (the yard map, unchanged) and History. Inventory joins later as a third tab.

**Notes on a planting.** Every planting gets one optional free-text Notes field with room for a long entry. Helper text suggests what to include: how much it produced, when it peaked, pests or problems, and whether you'd grow it again. Notes stand in for separate yield, harvest or outcome fields. A harvest isn't its own event, and how a planting ended (harvested, failed, pulled early) goes in the notes too.

**When notes get written.** The user can add or edit notes at any time: while the crop is still in the ground (some produce for months), when clearing it, and after it's cleared. Clearing a crop asks for notes along with the removal date, filled with any notes so far. Notes never block clearing.

**History tab.** A list of every crop that has gone in the ground, still growing or cleared. Planned crops aren't listed. Each square's planting is its own row, so six tomato squares are six rows. Each row shows the crop and variety, the bed, when it went in, when it came out (or that it's still growing), days in the ground, and the first line of the notes. Searching by crop or variety ("tomato") narrows the list. Tapping a row opens that planting's details with its full notes, which the user can edit. Notes are the only thing that changes there, even for a crop still growing; crops are cleared from the map.

**Design.** Approved 2026-12-06: [planting history design](https://claude.ai/artifact/GA67zhQtwR477yEXXagyja), with a clickable prototype (repo source: [docs/design/planting-history](design/planting-history/Main.dc.html)). History lists plantings under the year they went in, with search above the list. Notes are written in one full-screen editor, reached from History details or from a Notes card on the square's sheet in Garden. Clearing becomes a bottom sheet that holds the removal date and the notes.

**Tech spec.** Approved 2026-12-06: [planting history tech spec](https://claude.ai/artifact/2dTiw3xkskDMv6YMXtJU7T) (repo: [tech-spec-history.md](tech-spec-history.md)), built in four steps: the data change, notes on the map, tabs with the History list, then History details.

## Technical notes

- **History already exists.** Clearing sets a removal date and never deletes the row, so every crop cleared since the multi-bed update was installed shows up on day one, with empty notes. Plantings from before that update were wiped by it.
- **Three new fields.** One holds notes, up to 5,000 characters. One marks canceled plans, because today a canceled plan looks the same as a crop pulled the day it went in. One saves the bed's name when a crop is cleared, so renaming a bed later doesn't change its history. The database migration keeps existing data and works for Auto Backup restores. Because older data can't tell a canceled plan from a same-day pull, the migration treats every crop removed the day it went in as a canceled plan and hides it from History. The rows themselves are kept.
- **Archived beds.** Plantings from an archived bed still appear, because history follows the plant. Each planting shows the bed's name as it was when the crop was cleared (its current name while still growing), with no marker for removed beds.
- **Tabs are new plumbing.** The app has no navigation today; the map is its only screen. Tabs add a navigation layer, and the map keeps its zoom and position when the user switches tabs and back.

## Assumptions

- History lists every crop that has gone in the ground, still growing or cleared, newest planted first. Planned crops appear once their planting date arrives.
- Canceled plans don't appear in History, since they never went in the ground. They and their notes stay in the data, so a later release can show them.
- Notes hold up to 5,000 characters, about two pages.
- Search matches crop and variety only, not words in the notes.
- Newest-first plus search is enough. No filters by bed or year in this release.
- After clearing, only notes can be changed. Fixing a past planting's crop or dates, or deleting it, waits for a later release. That's in the backlog.
- Logging plantings from before the app (backfill) and bed-level history go to the backlog.
