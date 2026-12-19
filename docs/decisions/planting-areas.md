# Planting area decisions

The data layer behind planting areas and sowing (schema v6). Newest first. Each entry records what we decided and why, so we don't relitigate it. Other data decisions are in [data.md](data.md). Other areas: [decisions index](README.md).

## 2026-12-18: Planting areas data layer (schema v6)

Implements PR 1 of the [planting areas tech spec](../in-progress/planting-areas/tech-spec.md).

**An area is four columns on the planting, in 1/8 inch units.** `areaLeft`, `areaTop`, `areaWidth` and `areaHeight` are whole numbers, 96 to the foot, in bed coordinates before rotation like the row and column they replace. Whole units keep overlap checks exact and the migration lossless. Rejected: decimal feet (rounding), whole inches (too coarse for an even grid of plants), an `areas` table with size history or polygons (one area per planting for life).

**Sowing is explicit.** `plantings.sowing` is `SOWN` or `PLANTED`, stored by name; `plantCount` is null when sown and at least 1 when planted, and the entity rejects anything else. Rejected: reading "no count" as sown, which can't tell an unfilled form from a sowing. `crops.sowing` (nullable) remembers the method last saved for the crop, so the form can preselect it. Rejected: reading the newest planting (every migrated planting is planted) and a separate preferences store (crop rows already follow renames). Editing a planting to sown drops its count; the repository does it so no caller can leave a count behind.

**Overlap is a repository rule, not an index.** The unique index on `activeMarker` guarded one planting per square; with rectangles no index can, so `plant` and `changeArea` re-read the bed's active plantings in one transaction and throw `AreaOverlapException` carrying the ids in the way. Planned plantings count, since they claim their ground; shared edges don't. `activeMarker` is gone with its index; a plain `bedId` index replaces it. Interplanting would later relax this one check.

**Migration 5 to 6 rebuilds `plantings`.** SQLite can't drop columns or an index in place, so it copies every row (cleared, canceled and archived-bed ones too) into `plantings_new` as a one-foot area at `column * 96`, `row * 96` and marks it `PLANTED` with its count, then swaps and reindexes. Nothing is dropped on the way out, and `fallbackToDestructiveMigration` stays banned.

**The edge math is pure, in `BedAreas`.** Snap is one unit and a hidden constant. The magnet's reach, a distance in bed units, comes from the UI so it can keep a screen distance at any zoom. The minimum side is 16 units (2 in), in the geometry and the repository.
