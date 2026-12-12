# PRD: Multiple garden beds

Status: Shipped · Owner: Justin · Last updated: 2026-12-06

## Problem

V1 tracks one 4x8 bed. Real gardens have several beds of different sizes, and remembering what sits where gets hard past two or three. A list of beds doesn't fix that: the gardener thinks about the yard spatially, so the app should too.

This release replaces the single bed with a yard map. The user builds their yard from scratch, adds up to 20 beds, and arranges them to match reality. The [v1 PRD](../v1/prd.md) still governs what happens inside a bed (planting, editing, clearing).

## Goals and success

1. See the whole garden on one screen and know where every bed is relative to the others.
2. Manage beds (add, size, arrange, rotate, remove) without leaving the yard map.
3. Never lose planting history, even when a bed is removed.

Success: a user can add, size, arrange, rearrange, orient and remove up to 20 beds in one yard. Concretely:

- All 20 beds fit on the map at once, and the user can zoom in far enough to tap any square.
- The app never allows a bed outside 1 to 10 ft per side, a 21st bed, or two beds that overlap.
- A bed with crops in it can't be removed, and removing a bed never deletes planting history.
- Every interaction matches the approved design.

Anything not described here is out of scope. Future ideas live in the [backlog](https://claude.ai/artifact/Fi4Ht7ugv2okryRDHJWagd).

## What it does

**Yard map.** The home screen is a map of the user's yard. The user pans and zooms to see the whole garden or one bed up close. The yard has no fixed size; the map grows to fit the beds, and the user never enters yard dimensions. A new install starts with an empty yard and a clear way to add the first bed. One yard per app.

**Add a bed.** The user enters a width and length in whole feet, 1 to 10 per side, and the bed appears on the map as a rectangle of one-foot squares. A 4x8 bed and an 8x4 bed are the same shape; rotation decides how it sits on the map. Each bed gets a default name ("Bed 1", "Bed 2") the user can change. A yard holds at most 20 beds. A bed's size is fixed once created; changing size in real life means emptying and rebuilding the bed, so the user removes it and adds a new one.

**Arrange and orient.** The map is to scale. The user moves beds to match their real positions and spacing, and beds snap to a one-foot yard grid. Beds can't overlap. The user rotates a bed in 90-degree steps.

**Beds and their contents on one surface.** From the map, the user can select a bed to manage it, or select a square inside it to plant, view, edit or clear, without switching screens. Planting behavior is unchanged from v1. How selection and manipulation work is a design problem; the designer proposes the interaction model.

**Remove.** A bed can be removed only when it has no active plantings. If it still has crops, the app blocks removal and tells the user to clear every square first. There is no bulk clear: harvesting will carry its own data later (yield, notes), so each planting ends on its own. Removing a bed with no planting history deletes it. Removing a bed with history archives it: it disappears from the map, and its plantings stay in the database for future rotation and yield features. There is no way to restore an archived bed in this release, and archived beds don't count toward the 20-bed cap. Planned plantings count as crops, so they block removal too.

**Design.** Approved 2026-12-05: [yard map mockup](https://claude.ai/artifact/1pNL5NboT1FY8zqX7oVaDE) (repo source: [docs/shipped/multi-bed/design](design/Main.dc.html)). One map handles both planting and bed editing. Taps plant squares, and zoomed out, a tap zooms to the bed first. Press and hold a bed, or tap its name tag, to open its edit tray: drag to move, rotate, rename or remove. A bed dropped on another slides back. Removal is blocked while squares have crops, and Show squares outlines them. Bed names sit above each bed and are shortened with "..." when they don't fit. Copy, field labels and date hints follow the approved [copy and form polish](https://claude.ai/artifact/AqoURtMqdZkeYzMbYsaHa6) design, 2026-12-06 (repo source: [docs/shipped/copy-form-polish/design](../copy-form-polish/design/Main.dc.html)).

## Technical notes

- **Fresh start.** The app has no real users, so the v1 default bed and any test data are discarded rather than migrated.
- **New bed fields.** Beds gain a yard position, a rotation and an archived state. Squares keep their bed-local row and column, so rotating or moving a bed never changes planting history. The data layer enforces the size, count and overlap limits, not just the UI. Coordinate and rotation details go in the decisions log during build.
- **History is never deleted.** The database already blocks deleting a bed that has plantings, which is why removal archives instead.
- **Tech spec.** Approved 2026-12-05: [multi-bed tech spec](https://claude.ai/artifact/Wm9PKykURWyDLPoAWsbYYE) (repo: [tech-spec-multi-bed.md](tech-spec.md)). It covers the schema, coordinates, repository API, rendering and the four-PR build sequence.
