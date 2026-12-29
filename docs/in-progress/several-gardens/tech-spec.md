# Tech spec: Several gardens

Status: Approved (Justin, 2026-12-28) · Owner: Justin · [Review doc](https://claude.ai/artifact/4StL2ZThbJMqq4YwokQi21)

She can add gardens, name them, switch between them, move a bed from one to another and remove one, with or without an account. It is part of 2.0 and of the [accounts PRD](../accounts/prd.md), but it needs no server, so it could ship on its own.

The build follows the approved [design](design/) ([canvas](https://claude.ai/artifact/HXBTdxQeVawXdphp2Uehmy)) for every screen and state. The app’s words are in [design/strings.md](design/strings.md).

## How it works

A garden is a map. Switching gardens changes the Garden tab, and everything else covers all of them.

| Belongs to one garden | Belongs to her, in every garden |
| --- | --- |
| Its name, ZIP code and zone | Seed packets, crops and varieties |
| Beds, and the plantings in them | Usual and saved reminder timings |
| Those plantings’ reminders and harvests | App settings and the harvest count behind the basket animation |

- **In the database.** A new `gardens` table holds each garden’s name, ZIP code, zone, created date and removed date. Beds get a `gardenId`. Plantings, reminders and harvests follow their bed and don’t change. Rejected: a separate database file per garden, because seeds, To do, History and notifications span all of them.
- **Screens.** The map reads one garden’s beds. To do, History and notifications already read every bed, so they only add the garden’s name, shown once she has two. The next-reminder bar on the map covers every garden too.
- **Filtering To do and History.** With two or more gardens, each has a garden filter that starts on all gardens. The filter lives in each screen’s view model, so it resets when the app is reopened and nothing is saved. It covers the To do calendar and combines with search in History. History also lists removed gardens that have plantings, so their rows and names stay in the database. If the chosen garden is removed, To do goes back to all. The reminder bar and notifications ignore the filter.
- **Limits.** Each garden has its own 20-bed limit and bed names. A garden’s name is unique and at most 30 characters. She can add up to 10 gardens. Signing in can take her past 10, because we never drop one.
- **ZIP code.** She enters it once. It’s saved on the phone and, once she’s signed in, to her account, so a new phone never asks again. A new garden starts with the ZIP code of the one she has open. She can change it in Settings. With two or more gardens, it’s under Gardens there, on each garden.
- **Switching.** Each garden’s map keeps its own zoom and position, and a selection or an open tray never carries over. The phone remembers which garden was open. Tapping a notification for another garden switches first.
- **The first garden.** The update puts every existing bed in one garden called “My garden”, today’s title.
- **Moving a bed.** It takes its plantings, reminders, harvests and history along and lands on open ground. It gets a number if the name is taken, and she can undo the move. Moving a single planting between gardens is left out.
- **Removing a garden.** Growing crops are cleared as of today, planned ones are canceled and its history stays. This can’t be undone. A garden where nothing was ever planted or planned is deleted. She can’t remove her only one.

## “You can’t undo this.”

Across the whole app, every dialog with this warning shows it on its own line, bold and red. PR 3 adds one shared component and string for it in `ui/components`. It replaces the sentence inside `remove_body_delete`, `remove_body_archive`, `packet_delete_body` and `settings_reset_body`, and the remove garden and delete account dialogs use it too.

## Database changes

This is version 10. Crop timing takes version 9, which adds the zone a suggestion was for to each planting. That is saved online like the rest of the planting. Its table of received suggestions is only a local copy and isn’t.

- **Permanent IDs.** Gardens, beds, crops, plantings, packets, reminders, saved reminders and harvests each get a `uid`, a random UUID with a unique index. The migration fills it in for existing rows. The number IDs stay for use inside the app. Rejected: replacing them, because every screen and notification uses them.
- **Gardens.** `gardens` and `beds.gardenId`, as above. SQLite can’t add a required link to an existing table, so the migration rebuilds `beds`, the way version 6 rebuilt `plantings`. Crop timing keeps the ZIP code and zone in settings. They’re copied to the first garden, and from then on only the garden holds them.
- **Usual timings** use their type as the ID, since she has one of each.
- `online_collections` holds one row per collection: its ID, the account it was saved to, its last change number and last saved time.
- **`saved_records`** holds a fingerprint and change number for every record already saved online.

Crop timing ships the first migration that both phones share, so that path is proven by then. Rebuilding a table that others link to is still new on iPhone, so PR 2 tests that first.

## Test plan

- **Migration:** a full version 9 garden upgrades with a unique ID on every row, every bed in “My garden”, and nothing else changed, on both phones. An empty garden upgrades too.
- **Several gardens:** two gardens with a bed of the same name in the same place, limits counted per garden, and notifications, To do and History for the garden that isn’t open. Removing a garden with growing, planned and harvested crops. Moving a bed and undoing it. Filtering To do and History, including by a removed garden.

## Build PRs

Both wait until the iPhone fixes and crop timing are on `main`, and `main` is merged into the accounts feature branch. Line counts are estimates and leave out tests and schema files.

| PR | What it delivers | Files | Lines |
| --- | --- | --- | --- |
| **2. Phone data** | Permanent IDs, the gardens table, the migration, and rules per garden. Nothing visible | `data/entity/*`, `data/dao/*`, `GardenDatabase.kt`, `GardenRepository.kt`, new `GardenList.kt`, both phones’ database setup, `shared/schemas`, `scripts/compare-gardens.py` | 1,200 |
| **3. Several gardens** | Naming, adding, switching and removing gardens, moving a bed, garden names in To do, History and notifications, the garden filter, and the shared “You can’t undo this” line | New `ui/gardens/`, `ui/yard/*`, `ui/todo/*`, `ui/history/*`, `notifications/*` | 1,500 |

### Traps for the builder

- The glossary in `docs/code-style.md` calls the one map of all beds the yard. Update “Yard” and add “Garden” before the code uses either.
- Crop timing puts the ZIP code row in Settings. With two or more gardens, PR 3 moves that row to Edit garden, using crop timing’s shared ZoneForm.
- iPhones have shared migrations from here on, so a schema change needs a test on both phones.
- `docs/code-style.md` is almost at its size limit, so trim something when adding “Garden”.
