# Tech spec: User accounts and online storage

Status: Approved (Justin, 2026-12-28) · Owner: Justin · [Review doc](https://claude.ai/artifact/4StL2ZThbJMqq4YwokQi21)

Firebase signs her in with Google, and Cloudflare stores her gardens under an account ID, never an email. The phone’s copy stays the main one, and the app sends only what changed. It costs $0 to start.

This implements the [PRD](prd.md) and the approved [design](design/) ([canvas](https://claude.ai/artifact/V1B2dvrLC1aASKk7kruMwJ)). The app’s words are in [design/strings.md](design/strings.md), and why we chose this shape is in [accounts decisions](../../decisions/accounts.md). Two parts have their own specs: the [server](../accounts-server/tech-spec.md) and [several gardens](../several-gardens/tech-spec.md).

## Saving

1. A few seconds after anything changes, the app turns every record into JSON and compares fingerprints with `saved_records`.
2. It sends what is new, changed or deleted. Parents go first, such as a bed before its plantings, so a save that stops partway still leaves a garden we can restore.
3. When the server confirms, it updates `saved_records` and the saved time.

Comparing everything catches every kind of change, including Undo and migrations, and needs no edits to the repositories. If the app is killed mid-save, the next comparison picks up where it left off. Rejected: database triggers and a queue of changes, because either can miss a change and never notice.

The app also saves when she leaves it. With no connection, Android saves later in the background. An iPhone decides for itself when apps may run in the background, so a change made offline may wait until she next opens Heirloom.

**When saving waits.** With no connection, Settings and the Account page say she’s offline. If there is a connection and saving still fails, they say it couldn’t save. The phone notes when its oldest unsaved change was made. After 7 days, a sheet tells her once, and again only if it happens after a successful save. It offers “Try again” when saving fails, and only “Dismiss” when she’s offline.

**Settings that are saved:** the notifications switch, the timing suggestions switch, the basket animation switch and the basket’s random seed. Phone-only facts, such as whether she was asked about notifications, are not.

**How a bed is saved.** The phone’s database keeps whole feet and quarter turns. A saved bed uses a more general form, so beds can later turn to any angle or be round without converting anyone’s garden:

| Field | Holds |
| --- | --- |
| `shape` | `Rectangle`, the only shape in 2.0 |
| `width`, `length` | Its size before turning: columns, then rows |
| `centerX`, `centerY` | The middle of the bed in the yard |
| `angle` | Degrees clockwise, from 0 up to 360 |

Lengths are whole eighths of an inch, like a planting’s area, so 2.0’s beds convert exactly both ways. Every field is always written.

## Signing in: what happens to the gardens

| On this phone | In her account | What the app does |
| --- | --- | --- |
| Gardens | Nothing | Saves them online |
| Nothing | Gardens | Restores them all |
| Gardens | Different gardens | Keeps them all, on the phone and online |
| The same garden | The same garden | Keeps the changes from both, without asking |
| Gardens saved to a different account | Anything | Asks first: add copies to this account, or cancel signing in |
| Nothing | Nothing | Starts saving once she adds something |

“Nothing” means no beds, packets, saved reminders or changed settings. A phone with packets and no beds adds its packets, but no garden. If two gardens share a name, the phone’s becomes “My garden 2”, and she can rename it.

**Seeds and settings combine.** Packets from both sides are kept, and crops with the same name become one. The account’s reminder timings and settings win over the phone’s.

**Merging the same garden.** Both sides have changed when an old phone comes back with edits it never saved. `saved_records` shows which side changed each record:

- If only one side changed it, that change is kept.
- If both did, the online one wins, because that’s the phone she’s been using.
- A phone’s bed whose ground is now taken moves to open ground.
- A phone’s planting can’t be added if its spot is taken or its bed is gone. The app tells her which one, with its bed and date, and keeps that list on the phone until she closes it.

**A different account.** Asking first keeps one person’s garden out of another’s account. The first account’s gardens don’t change either way.

**Order.** The app signs in with Google, looks up the account, asks about a different account if it has to, then loads and checks everything. Only then does it create the account or make this phone the active one. If loading fails or she cancels, she’s signed out, this phone is unchanged and her other phone keeps saving. If she has no Heirloom account at that point, the app also deletes the sign-in record Firebase just made.

**Restoring** downloads and checks everything before it touches the phone. One transaction then updates the phone, so a failure leaves it as it was. Afterward the app opens her account’s most recently changed garden, drops any pending Undo and resets notifications.

**A garden saved by a newer Heirloom** asks her to update the app first. The button opens the store she installed from, or our website for a copy from GitHub. When a later database version changes what a field means, its migration also ships a converter for saved records, with a test.

## Moving to another phone

Signing in on a new phone makes it the active one. The old phone checks whenever it’s opened or saves. It then signs out, and tells her once that she signed in on the other phone, by name. An expired sign-in does the same, without naming a phone. Its gardens stay, with any changes it hadn’t saved. Signing in there makes it the active phone again and combines both, following the table above. The tradeoff is that someone who switches between two phones signs in each time. The phone’s ID stays out of backups, so a restored phone always counts as new.

**Phone names.** Many Android phones report a code such as SM-S921U instead of a name. Pixels use their model name, iPhones say “iPhone”, and the rest use the maker, such as “Samsung phone”. If both phones would have the same name, or the maker is unknown, the app says “other phone”. Rejected: the name she gave the phone in its settings, because it often includes a person’s name.

## Signing out

Opening the Account page starts a save, so there’s rarely anything unsaved by the time she signs out. If there is, the dialog says so. Once she confirms, the app tries one more save for up to 5 seconds, then signs out either way. However a phone was signed out, it remembers its account and what it had saved. So signing in again merges, a different account asks first, and Settings says “Sign in” instead of “Create an account”. Deleting the account clears this.

## Sign-in details

- **Shared code** talks to a small `SignIn` interface. Android implements it in `app/` with Credential Manager and Firebase, and the iPhone implements it in Swift. Rejected: community wrapper libraries, because sign-in shouldn’t depend on their update schedule.
- **Reinstalling on iPhone.** Firebase’s sign-in probably survives an uninstall there (not tested). On a fresh install, the app clears it and starts from the normal first screen.
- **Google sign-in on Android needs Google Play services.** Without them, the offer never appears, Settings says why, and everything else still works. If they only need updating, Google’s own prompt handles it.

## When the offer appears

The app records the date of its first open, or the first open of 2.0 for people who update. It shows the screen then, and once more 7 days later if she has planted something and never signed in on this phone. The second one waits until the app is opened normally, not from a notification. These facts stay out of backups, so a new phone shows the screen, and its sign-in option, again.

## Deleting an account

1. She confirms with Google. If she picks a different Google account, nothing is deleted.
2. Our [server erases](../accounts-server/tech-spec.md) everything it holds, including items she deleted earlier.
3. The app deletes the Firebase user. If that fails, it retries and doesn’t create a new account in the meantime. Google keeps the sign-in record, including her email, in backups for [up to 180 days](https://firebase.google.com/support/privacy.md).
4. The gardens on the phone stay, no longer linked to any account. Her other phones keep theirs too. The next time one is opened, it signs itself out and says the account was deleted.

The web page at `heirloomgarden.app/delete-account` does the same thing after she signs in there, because Google Play [requires](https://support.google.com/googleplay/android-developer/answer/13327111?hl=en) a way to delete without the app. It loads Google’s sign-in code only after she taps the button, so the rest of the website is unaffected. It also gives the support address for anyone who can’t sign in, and says how long Cloudflare’s and Google’s backups last. If she has no Heirloom account, the page says so and deletes the sign-in record Firebase just made.

## Privacy policy and store forms

- **Google (Firebase):** email address, name if the provider shares it, sign-in method, user ID, [IP address and device details](https://firebase.google.com/docs/android/play-data-disclosure).
- **Cloudflare:** the garden, ZIP code, notes, settings, phone model, a random phone ID, and how many suggestions she used and what they cost. Justin could technically read these, and the policy says so. Items she deletes stay on our server until she deletes her account, and the policy must say that too, and that she can ask to have one erased sooner.
- **ML Kit, the packet scanner on Android:** it [reports usage data to Google](https://developers.google.com/ml-kit/android-data-disclosure). Today the app blocks this by having no internet permission. Crop timing brings that permission, so this starts with whichever release comes first. We’ll try to switch it off in the app’s manifest and prove it with a network capture. If that fails, the policy and store forms must list it.

## Test plan

- **Merging:** a record changed or deleted on one side and on both, taken ground, a taken spot, and a bed that’s gone.
- **Beds:** every size and quarter turn, on both sides of zero, converts to a saved bed and back unchanged.
- **Newer format:** a planting whose bed is an unknown kind asks for an update and changes nothing.
- **Round trip:** save a garden that uses every field, restore it to an empty phone, and compare them with `scripts/compare-gardens.py`. A second test fails if a new database column isn’t saved online.
- **Saving:** add, edit, delete and Undo each send exactly the right records. Killing the app mid-save loses nothing.
- **Empty states:** signing in with nothing on the phone, nothing online, or neither. Restoring a garden with beds and no plantings, and one with packets and no beds.
- **Signing in:** one test for each row of the table under “Signing in: what happens to the gardens”.
- **Canceled and failed sign-ins:** the phone is unchanged, the other phone still saves, and no account or Firebase record is left behind.
- **Deleted elsewhere:** after deleting on one phone or on the web, the other phone signs itself out, keeps its gardens and never recreates the account.
- **Signed out by another phone:** the old phone keeps its unsaved changes, and signing in there combines both and signs the new phone out.
- **Unsaved for 7 days:** the sheet appears once, stays away after “Dismiss”, and can appear again after a save. Not when there’s nothing to save.
- **Offer dates:** new install, update, day 6, day 7, nothing planted, already signed in.
- **By hand, once, at the end:** Android to Android, Android to iPhone and iPhone to Android, each in under two minutes. Also airplane mode, deleting in the app and on the web, and a Google backup restore followed by sign-in. The iPhone checks run on the simulator until we have a real one.

## Build PRs

PR 1 is the [server](../accounts-server/tech-spec.md) and can start first. PRs 2 and 3 are [several gardens](../several-gardens/tech-spec.md). PRs 2 to 7 wait until the iPhone fixes and crop timing are on `main`. All seven merge into one feature branch. Line counts are estimates and leave out tests.

| PR | What it delivers | Files | Lines |
| --- | --- | --- | --- |
| **4. Records** | Records to and from JSON, comparing, restoring and merging. Nothing visible | New `data/online/` | 1,500 |
| **5. Sign in and save, Android** | Create an account screen, Google sign-in, saving, account status in Settings, offer dates | New `ui/account/`, `data/online/GardenSaver.kt`, `AppContainer.kt`, `HeirloomApp.kt`, `ui/settings/*`, `app/` sign-in, background save and backup rules, `libs.versions.toml` | 1,500 |
| **6. Second phone and leaving** | Restore, what sign-in added, active phone, sign out, delete, the web page | `ui/account/`, `data/online/`, `ui/settings/*`, `site/` | 1,400 |
| **7. iPhone, and wrap-up** | Google sign-in, background save, tour steps, README, release notes, privacy and Help text | `iosApp/Heirloom/*`, `iosApp/project.yml`, `shared/src/iosMain/`, `site/copy.md`, `README.md`, `docs/` | 1,200 |

### Traps for the builder

- Website changes go live as soon as they reach `main`. The new privacy and Help text must merge with the release, not before.
- `AndroidManifest.xml` strips the internet permission on purpose. Read the ML Kit note above before touching it.
- Release, debug and Play builds are signed with different keys. Google sign-in fails until each key’s fingerprint is in Firebase. Debug builds use their own Firebase project.
- Record names must match `server/test/sample-garden.json`. PR 4’s tests read that file.
- In 2.0, any new kind of item or field raises the garden’s format version, because the app drops what it doesn’t know. [Shared gardens](https://claude.ai/artifact/754Mv4NTXHjhdKnWjrWrBL) changes that. A bed 2.0 can’t hold exactly counts as a newer format too. Check the version before reading any records.
- Leave default values out of the JSON, except a bed’s. Otherwise adding a field makes every phone save its whole garden again.
- Restored rows need new number IDs that were never used on that phone. Old notifications may still hold the old ones. Harvests go in by the order they were logged, because the basket animation counts them that way.
- Android backups leave out Firebase’s sign-in files, the phone’s ID and the offer dates.
- Firebase’s app config files can be public, but restrict their keys to our apps. Never create a Firebase service key.

### Setup only Justin can do

- Before PR 5: two Firebase projects, for testing and release, with Google sign-in on.
- Before release: two-step sign-in on the Google and Cloudflare accounts that own these projects, the new privacy policy approved, and Play’s Data safety form updated.
