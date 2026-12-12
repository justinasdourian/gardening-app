# Data layer decisions

Room schema, migrations, entities, repository rules and data limits. Newest first. Each entry records what we decided and why, so we don't relitigate it. Other areas: [decisions index](README.md).

## 2026-12-12: Editing a packet's variety

Implements PR 4b of the [seed inventory spec](../in-progress/seed-inventory/tech-spec.md).

**The form decides the scope, the repository enforces it.** `PacketFormViewModel` asks "Rename X everywhere, or just this packet?" only when the crop is unchanged, other packets or plantings use the old variety, and the new name isn't a variety the crop already has (that just moves this packet). A change of spelling alone (same `CropNames.key`) calls `updatePacket(renameVarietyEverywhere = true)` without asking, because a "just this packet" save would snap back to the spelling other rows already use. Rejected: always asking, which nags for a typo fix.

**The crop field locks on planted-from, the repository decides the rest.** The form shows the crop read-only when plantings in the ground link the packet, the same list the packet sheet shows. A packet linked only by a planned planting is also locked in the repository; the form learns that from `PacketCropLockedException`, restores the crop and shows the locked copy. Rejected: a new "any link" field on `SeedPacket` just to lock one case up front.

## 2026-12-12: Names, renames and variety spelling

Implements PR 2 of the [seed inventory spec](../in-progress/seed-inventory/tech-spec.md).

**Names compare by key.** Type-ahead draws on plantings and packets, deduplicated by `CropNames.key`; varieties are filtered in Kotlin because SQLite folds only ASCII case. A variety saves as the crop first spelled it, so "sungold" becomes "Sungold"; fixing a spelling is a rename. Alternative: keep what was typed, rejected because type-ahead would list near-duplicates.

**Renames can't merge.** Renaming onto a different existing crop or variety is blocked (merging is backlog); a case-only change is allowed. A variety rename also rewrites cleared and canceled plantings, for its crop only.

## 2026-12-12: Seed packets data layer (schema v4)

Implements PR 1 of the [seed inventory spec](../in-progress/seed-inventory/tech-spec.md).

**Migration by ALTER.** `seed_packets` is created and `plantings` gains a nullable `seedPacketId` foreign key with `ALTER TABLE ADD COLUMN`; Room accepts it, so no rebuild. The migration test proves it and that the key is enforced.

**Amount is stored as text.** `SeedAmount.stored` ("FULL", "SOME", "LOW", "EMPTY") is what the converter writes, so reordering the enum can't change data.

**Limits live in `SeedRepository`, not the entity.** Year runs 1900 to next year, which needs a clock (injected, so tests can fix it). Seed count, source and notes are checked there too.

**The crop is locked by any link.** A packet's crop can't change while any planting links to it, planned or canceled included, because a link must always match the crop. Deleting is blocked only by plantings in the ground, as History counts them; the rest are unlinked. `deletePacket` takes `today` for that rule.

**`CropRepository` owns the crop catalog.** `GardenRepository` exposes it as `crops` and `SeedRepository` shares it, so crop rules live once.

## 2026-12-06: Planting history data layer (schema v3)

Implements PR 1 of the [planting history tech spec](../shipped/history/tech-spec.md).

**Canceled is a flag.** `plantings.isCanceled` marks a plan canceled before it went in; its removal date stays its planned date. Today a canceled plan looks the same as a crop pulled the day it went in, and History must hide one and show the other. Alternatives: a status enum (active, cleared, canceled), rejected because active and cleared already derive from `removedDate` and two sources would drift; deleting canceled rows, rejected because rows are never deleted and the PRD keeps their notes.

**Bed name is copied at clearing.** `clearedBedName` is set when a planting is cleared (or canceled), so renaming a bed later doesn't rewrite its history. While growing, History shows the bed's current name: the query returns `COALESCE(clearedBedName, beds.name)`, so the rule lives in one place. Alternative: a bed-name history table with date ranges, rejected as more code for a question only History asks.

**Migration 2 to 3 hides same-day pulls.** It backfills `clearedBedName` with each bed's current name and sets `isCanceled` where `removedDate = plantedDate`. This also hides a crop that was really pulled the day it went in, which is almost always a correction; the rows stay. The alternative, marking none, would list every canceled plan in History as a zero-day planting. `fallbackToDestructiveMigration` stays banned.

**Notes limit counts code points.** 5,000 Unicode code points, so an emoji counts as one, matching a counter the user sees. Notes are cleaned in the repository: trailing whitespace trimmed, blank becomes null, line breaks kept. Alternative: count UTF-16 chars, rejected because an emoji would count twice.

**Notes are required on `clearSquare` and `updatePlanting`.** A caller can't wipe notes by leaving the argument out; the map passes the planting's existing notes until PR 2 adds the editor. Alternative: default to null, rejected because it silently erases notes.

**The clear dialog remembers whether it cancels a plan.** `Overlay.Clear.isCancelingPlan` is fixed when the dialog opens, so a confirmation after midnight can't turn a cancel into a clear. `cancelPlan` then fails and the dialog shows its error.

## 2026-12-06: Active beds can't share a name

The add and rename dialogs accepted a name another bed already had, so the map could show two "Bed A" tags.

**Decision.** `GardenRepository.addBed` and `renameBed` throw `BedNameTakenException` when another active bed has the same name, compared with `CropNames.key` (trimmed, whitespace-collapsed, case-insensitive). Archived beds don't count, so a name frees up once its bed is archived. The dialogs show an inline error and stay open. Alternatives: auto-suffix the name ("Herbs 2"), rejected because the user didn't choose that name; a database unique index, rejected because it can't ignore archived beds without a partial index and a migration.

## 2026-12-05: Multi-bed data layer (schema v2)

Implements the [multi-bed tech spec](../shipped/multi-bed/tech-spec.md). Decisions made while building it:

**Fresh-start migration.** `Migration(1, 2)` deletes plantings, crops and beds, then drops and recreates `beds`. `fallbackToDestructiveMigration` would also work but stays banned, and an explicit migration is covered by a test that opens a v1 database and validates it against the v2 schema.

**Migration test builds v1 by hand.** The spec called for Room's `MigrationTestHelper`, but in Room 2.8.5 it can't create a database under Robolectric (its driver rejects the resolved file path). The test instead builds a v1 database from the committed `1.json` and opens it through `Room.databaseBuilder` with the real migrations, which makes Room validate the result against the v2 entities. Same coverage, no extra dependency.

**Free-spot search has no flush fallback.** The yard has no edge and at most 19 other beds, so a spot with a 1 ft gap always turns up; the spec's flush second pass would be dead code.

**Search centers the new bed on the target.** `findOpenPlacement` treats `near` as where the bed's center should land, so it appears mid-screen, not hanging off it.

**Exceptions for state, not input.** Too many beds, overlap and a non-empty bed throw `IllegalStateException` subclasses, like `SquareOccupiedException`, because they depend on what is in the yard. Bad sizes, blank names and out-of-range coordinates throw `IllegalArgumentException` from the repository and the `BedEntity` guards.

**Removal outcome as an enum.** `removeBed` returns `BedRemoval.Deleted` or `Archived` so the UI can say which happened. A bed with no planting rows at all is deleted; any history, even all cleared, archives it.

## 2026-12-05: Data layer design (v1)

**Tables.** `beds`, `crops`, `plantings`, as in the PRD. Squares have no table; a planting's bed, row and column identify its square. A bed's size is `rowCount` × `columnCount`; rows and columns are zero-based; the default bed is 8 rows by 4 columns. Foreign keys use RESTRICT, so deleting a bed or crop can never silently delete planting history.

**One active planting per square.** SQLite supports partial unique indexes (`WHERE removedDate IS NULL`), but Room can't declare them, and Room's schema check after a migration fails on any index it didn't create. Instead, `plantings` has an `activeMarker` column: `1` while the crop is in the ground, `NULL` once removed. A normal unique index on (bed, row, column, activeMarker) allows unlimited history per square but only one active planting, because SQLite treats NULLs as distinct. The entity derives the marker from `removedDate` and rejects inconsistent values, so the two can't drift. The repository also checks occupancy first so the UI gets a clear `SquareOccupiedException`.

**Dates.** Stored as ISO-8601 text (`2026-04-15`) via a `LocalDate` converter. No time or zone, so nothing shifts; text sorts correctly and is readable when debugging.

**Crop names.** Input is trimmed and internal whitespace collapsed. A separate `normalizedName` column (lowercased) has a unique index and drives matching, so "Tomato", " tomato" and "TOMATO" are one crop. The first spelling entered is the one displayed. Variety gets the same cleanup, and a blank variety is stored as null.

**Autocomplete.** Crop suggestions only include crops used by at least one planting, so a corrected typo drops out without needing a delete feature. Variety suggestions are scoped to the chosen crop and deduplicated case-insensitively.

**Validation in the repository.** Row and column within the bed, plant count at least 1, crop name not blank, removal date not before planting date, no clearing twice. Invalid input throws `IllegalArgumentException`. Future planting dates are allowed (they mean "planned").

**Migrations.** Schema JSON for every version is committed under `app/schemas`, and CI fails if the build produces a schema that isn't committed. Each version bump adds a `Migration` to `GardenDatabase.MIGRATIONS` plus a migration test. The builder never calls `fallbackToDestructiveMigration`.

**Tests.** Local JVM tests with Robolectric and an in-memory Room database, run in CI with `testDebugUnitTest`. No emulator needed.

**Room for later features.** Harvest dates and rotation attach to `crops` (days to harvest, plant family). Seed inventory is a new table keyed by crop and variety. Yield is a harvest table referencing a planting. Multiple beds already work at the data level. None of these needs changes to existing columns.

## 2026-12-05: One crop type per square in v1

Each one-foot square holds a single crop type plus its planting date. This matches how square-foot gardening is usually laid out and keeps the data model simple. Multiple crops per square (interplanting) can come later if we need it.

## 2026-12-05: Room for local storage

Garden data lives on the device. Room is the standard Android persistence library and works well with Compose and Kotlin coroutines. No backend or sync for now.
