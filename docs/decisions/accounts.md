# Account and garden decisions

Accounts, online saving, several gardens and shared gardens. Newest first. The server's own decisions are in [server.md](server.md). Other areas: [decisions index](README.md).

## 2026-12-29: Shared gardens

Approved by Justin in the [PRD](../in-progress/shared-gardens/prd.md), [design](../in-progress/shared-gardens/design/) and [tech spec](../in-progress/shared-gardens/tech-spec.md). Not built yet. The PRD's table has every product decision with its tradeoff.

- **People join a household, then its owner and members pick which gardens to share** (Justin). It has one owner, up to 10 people and one seed list. Rejected: inviting someone to a single garden, which needs separate seed lists.
- **Shared gardens can't be changed offline, with no exceptions** (Justin). The server accepts a change before any phone shows it. Rejected: merging offline edits, because two people could plant the same ground.
- **When sharing ends, the owner keeps the garden and everyone else gets a copy as of that moment** (Justin). Rejected: an archive.
- **Clear reminders and notification switches are personal** (Justin). Marking a reminder done is for everyone.
- **People change their name in Settings** (Justin). Rejected: the Household page.
- **No age question.** The privacy policy says the app is for people 13 and older (Justin).
- **Settings is a list of rows that open their own page,** including Timing suggestions and Animations (Justin). This changes the crop timing design.
- **Every change goes through the one database step, tried and undone before it is sent.** Rejected: a check in each function that changes data, because one would get missed.
- **The server refuses a phone that is behind on anything in the garden,** not only the records it sends.
- **Phones ask for news every 20 seconds.** Rejected: a live connection, which is one more thing to run for a goal of one minute.
- **One frozen copy on the server serves everyone who loses access.** Rejected: a copy each, which writes far more rows.
- **Invitation codes are signed, not stored,** so a leak of our database reveals no working links.
- **A seed packet with a variety never matches one without.** A wrong match can delete a packet. A missed one only leaves two.

## 2026-12-28: Several gardens

Approved by Justin in the [several gardens design](../in-progress/several-gardens/design/) and [tech spec](../in-progress/several-gardens/tech-spec.md). Not built yet.

- **A garden is a map with its beds, ZIP code and zone.** Seeds, reminder timings, To do, History and settings cover every garden (Justin). Rejected: a separate seed list per garden.
- **The garden's name in the header is the switch.** Rejected: a fifth tab and a side menu. With one garden, only a row in Settings shows.
- **To do and History show every garden, with a filter for one** (Justin). The filter resets when the app reopens, because one left on would hide reminders. The reminder bar and notifications ignore it.
- **Removing a garden clears its crops in one step** and keeps the history (Justin). It can't be undone.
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
- **The phone's copy is the main one, and one phone is active at a time.** Rejected: two active phones, which waits for shared gardens.
- **Changes are found by comparing every record with a saved fingerprint.** This catches Undo and migrations too. Rejected: database triggers and a queue of changes, because either can miss a change and never notice.
- **Permanent IDs sit beside the number IDs.** Rejected: replacing the number IDs, which every screen and notification uses.
- **Signing in never makes her choose a garden.** Every garden is kept, and two copies of the same one are merged. If both sides changed a record, the online one wins.
- **Sign-in is one small interface, written for each phone.** Rejected: community wrapper libraries, because sign-in shouldn't depend on their update schedule.
