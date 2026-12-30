# Account and garden decisions

Accounts, online saving and several gardens. Newest first. The server's own decisions are in [server.md](server.md). Other areas: [decisions index](README.md).

## 2026-12-30: A second phone, signing out and deleting

Implements PR 6 of the accounts plan.

**A phone that is behind downloads, merges and then saves.** It does so when the app is opened, at sign-in, when a save is refused as old, and after a save that was never answered. Rejected: saving the phone's copy on top of what moved online.

**What a phone gives up is sent to the server before it is taken off the phone,** so a failed send changes nothing and the merge can run again.

**What was sent and never answered is noted beside each record,** and settled against the account before anything is sent again.

**Delete account asks Google to confirm first.** If the sign-in record can't be removed afterwards, it is removed before anyone signs in again.

**Copies made for another account get new garden IDs,** so the first account's gardens are left as they are.

## 2026-12-30: Signing in and saving on Android

Implements PR 5 of the accounts plan.

**A deleted record keeps its row in `saved_records`,** with its change number and a marker fingerprint. The server refuses a record it has deleted unless the save names that number, so without it an Undo after a save blocks every save after it. No schema change.

**Background saves use `JobScheduler`,** which is in Android. Rejected: WorkManager, a library for one job that waits for a connection.

**`ACCESS_NETWORK_STATE` is declared again,** so the app can tell offline from a failed save. The ML Kit reporting service stays removed.

**The Firebase config files are not in git** while their API keys aren't restricted to our apps. A build without them has no account screens. Release builds need them supplied before accounts ship.

**Android backups leave out shared preferences,** which only Firebase uses, so a restored phone doesn't think it is signed in.

## 2026-12-30: Records, comparing and merging

Implements PR 4 of the accounts plan, in `data/online/`.

**A record is the same one whichever collection it is in,** so a moved bed is one bed when both sides or a half-finished save hold it twice. Its plantings, reminders and harvests follow it. A save sends additions before deletions.

**Harvest IDs are version 7 UUIDs,** which sort in the order she logged them, so a restore keeps the order the basket animation counts. Rejected: a logged-order field, which needs a column and changes when rows are renumbered on restore.

**"Remind me", the notice days, a planting's notification switch and a crop's remembered sowing are saved with her settings,** because a shared garden will keep them for each person.

**A link to a packet or saved reminder that isn't on the phone is noted in `kept_links`,** so saving again doesn't clear it. Rejected: clearing it, which loses it online too.

**Writing to the phone names what it replaces,** and refuses if anything changed since, so something typed during a download is never written over.

**A collection that wasn't downloaded deletes nothing.** A bed the phone added to a garden the account has since removed counts as gone, and its plantings are listed as left out.

**A garden's zone is saved as its name, such as "7b".** A number would lose the letter.

## 2026-12-30: The online copy decides

- **Every phone catches up with the account, and a household's phones with its shared garden** (Justin). Something removed in the account is removed everywhere. This replaces "the phone's copy is the main one". Rejected: bringing a removed garden back for a bed an old phone had added.
- **Unsaved changes that don't conflict are kept.** They aren't the account's yet, so they are added when the phone catches up. If both sides changed the same thing, the online version wins.
- **What an old phone added to a removed garden goes into History,** as if it had been there when she removed the garden. If the garden was deleted outright, because nothing had grown there or she deleted its history too, it's left out.
- **Whatever a phone gives up is kept on the server** like other deleted items, so we can bring it back by hand. Rejected: dropping it, because it was never online.
- **Only a record marked deleted counts as deleted.** Rejected: reading a missing record as deleted, which would let a lost upload empty a phone.

## 2026-12-30: How a bed is saved online

- **A saved bed holds a shape, size, center and angle,** in the [accounts tech spec](../in-progress/accounts/tech-spec.md). Beds may later turn to any angle or be round, and nobody's saved garden should need converting. The phone's database keeps whole feet and quarter turns until then.
- **Lengths are eighths of an inch,** the unit plantings use. Rejected: inches, which would put two units in one garden.
- **The position is the center.** Rejected: the footprint's top-left corner, which moves when a bed turns.
- **The side is called `length`,** which leaves `height` free for how tall something stands.

## 2026-12-29: Permanent IDs and gardens (schema v10)

Implements PR 2 of the accounts plan, the [several gardens spec](../in-progress/several-gardens/tech-spec.md).

**A row's `uid` has no default in Kotlin mappers.** `Reminder.toEntity` and the packet draft take it as an argument, because they rebuild a row from a model that leaves it out. Rejected: a fresh default there, which would give an edited row a new identity and save it online as a new one.

**The first garden is made only when something needs it,** so a phone with just seeds has none, and signing in adds no empty garden. The upgrade makes one only when there are beds.

**A ZIP code in settings moves to the garden on first read,** not in the migration, which can't read settings. It is removed from settings only after the garden holds it.

**Migration 9 to 10 rebuilds `beds`** while foreign keys are off, and carries `sqlite_sequence` over so a deleted bed's number is never reused. An Undo kept by a notification from before the update has no `uid`, and keeps the row's own.

**A garden name is unique among the gardens she has,** so a removed garden's name is free again, as with bed names.

## 2026-12-28: Several gardens

Approved by Justin in the [several gardens design](../in-progress/several-gardens/design/) and [tech spec](../in-progress/several-gardens/tech-spec.md). Not built yet.

- **A garden is a map with its beds, ZIP code and zone.** Seeds, reminder timings, To do, History and settings cover every garden (Justin). Rejected: a separate seed list per garden.
- **The garden's name in the header is the switch.** Rejected: a fifth tab and a side menu. With one garden, only a row in Settings shows.
- **To do and History show every garden, with a filter for one** (Justin). The filter resets when the app reopens, because one left on would hide reminders. The reminder bar and notifications ignore it.
- **Removing a garden clears its crops in one step** and keeps the history, unless she checks "Delete its history too" (Justin). It can't be undone.
- **A bed can move to another garden** with its plantings and history (Justin). A single planting can't.
- **"You can't undo this." is bold and red on its own line, in the whole app** (Justin). Rejected: underlined too, because it looks like a link.
- **One database, with a `gardens` table and `beds.gardenId`.** Rejected: a database file per garden, because seeds, To do, History and notifications span all of them.

## 2026-12-28: Account screens

Approved by Justin in the [account screens design](../in-progress/accounts/design/). Not built yet.

- **One screen creates an account or signs in,** so she never has to say which. It shows at first open, once more after 7 days if she has planted something, and stays in Settings (Justin).
- **Signing in on a new phone signs the old one out.** The app says "You're signed out" or "You're offline". Rejected: "stopped saving", which Justin found confusing. The tradeoff is that someone who switches between two phones signs in each time.
- **There's no Save button,** because saving is automatic. "Try again" appears only after a save fails, and the offline message opens by itself only after 7 days of unsaved changes.
- **Signing out and deleting leave the gardens on the phone.**

## 2026-12-28: How accounts and saving work

Approved in the [accounts tech spec](../in-progress/accounts/tech-spec.md). Not built yet.

- **Firebase for sign-in, Cloudflare for the rest.** Google holds her email and the sign-in security, and our server knows her only by an ID. A breach of our server would leak gardens with no emails. It is free up to [50,000 monthly users](https://firebase.google.com/pricing?hl=EN). Rejected: our own sign-in on Cloudflare, which would put emails, sessions and gardens in one database, and make a sign-in mistake ours. The cost is a second provider and Google's libraries in both apps.
- **Google only** (Justin). Rejected for now: Apple, which needs its $99 a year membership, and emailed codes, which Firebase doesn't offer. Sign in with Apple comes to both phones with the public iPhone release, because the App Store requires a [second option](https://developer.apple.com/app-store/review/guidelines/).
- **Our own account ID, with Firebase's in one column,** so we can leave Firebase later.
- **One phone is active at a time,** and it keeps a full copy. Rejected: two active phones, which waits for shared gardens. The online copy decides (2026-12-30, above).
- **Changes are found by comparing every record with a saved fingerprint.** This catches Undo and migrations too. Rejected: database triggers and a queue of changes, because either can miss a change and never notice.
- **Permanent IDs sit beside the number IDs.** Rejected: replacing the number IDs, which every screen and notification uses.
- **Signing in never makes her choose a garden.** Every garden is kept, and two copies of the same one are merged. If both sides changed a record, the online one wins.
- **Sign-in is one small interface, written for each phone.** Rejected: community wrapper libraries, because sign-in shouldn't depend on their update schedule.
