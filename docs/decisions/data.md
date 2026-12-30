# Data layer decisions

Room schema, migrations, entities, repository rules and data limits. Newest first. Each entry records what we decided and why, so we don't relitigate it. Seed inventory decisions are in [seeds.md](seeds.md), and planting area decisions in [planting-areas.md](planting-areas.md). Other areas: [decisions index](README.md).

## 2026-12-29: Permanent IDs and gardens (schema v10)

Implements PR 2 of the accounts plan, the [several gardens spec](../in-progress/several-gardens/tech-spec.md).

**A row's `uid` has no default in Kotlin mappers.** `Reminder.toEntity` and the packet draft take it as an argument, because they rebuild a row from a model that leaves it out. Rejected: a fresh default there, which would give an edited row a new identity and save it online as a new one.

**The first garden is made only when something needs it,** so a phone with just seeds has none, and signing in adds no empty garden. The upgrade makes one only when there are beds.

**A ZIP code in settings moves to the garden on first read,** not in the migration, which can't read settings. It is removed from settings only after the garden holds it.

**Migration 9 to 10 rebuilds `beds`** while foreign keys are off, and carries `sqlite_sequence` over so a deleted bed's number is never reused. An Undo kept by a notification from before the update has no `uid`, and keeps the row's own.

**A garden name is unique among the gardens she has,** so a removed garden's name is free again, as with bed names.

## 2026-12-24: One database, two SQLite engines

The data layer is in `shared/`, at the same version 8 with the same tables ([iOS](ios.md)).

**Android sets no driver,** so Room keeps the phone's own SQLite and the existing migrations. Rejected: the bundled engine on both phones, which changes what opens a gardener's file for no gain.

**The iPhone uses Room's bundled SQLite** and starts at the current version. `garden.db` and settings are in Application Support. Rejected: Documents, which the user sees, and Caches, which iOS empties.

**Notification history is in a `no_backup` folder** that iCloud Backup leaves out. Rejected: marking the file, because saving replaces it and drops the mark.

## 2026-12-14: The scan guesses less

**A saved variety counts only for its own crop, in whole words.** A short one such as “Red” also needs to say as much as the name beside the crop, or have a front line to itself. Rejected: any saved variety found anywhere, which the description trips.

**A crop read only from the description needs a matching name on the front** (“Mammoth” for “Mammoth Sunflower”), and a back line names the crop only when set as a title. Otherwise it stays blank. Rejected: the most-mentioned crop, which picks a companion plant.

**Days that sit with germination words, or equal days to sprout, aren’t days to maturity.**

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

**Migrations.** Schema JSON for every version is committed under `shared/schemas`, and CI fails if the build produces a schema that isn't committed. Each version bump adds a `Migration` to `GardenDatabase.MIGRATIONS` plus a migration test. The builder never calls `fallbackToDestructiveMigration`.

**Tests.** Local JVM tests with Robolectric and an in-memory Room database, run in CI with `testDebugUnitTest`. No emulator needed.

**Room for later features.** Harvest dates and rotation attach to `crops` (days to harvest, plant family). Seed inventory is a new table keyed by crop and variety. Yield is a harvest table referencing a planting. Multiple beds already work at the data level. None of these needs changes to existing columns.

## 2026-12-05: One crop type per square in v1

Each one-foot square holds a single crop type plus its planting date. This matches how square-foot gardening is usually laid out and keeps the data model simple. Multiple crops per square (interplanting) can come later if we need it.

## 2026-12-05: Room for local storage

Garden data lives on the device. Room is the standard Android persistence library and works well with Compose and Kotlin coroutines. No backend or sync for now.
